package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.location.Geocoder
import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.osmdroid.tileprovider.cachemanager.CacheManager
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tan

internal data class MapPinNode(
    val id: String,
    val title: String,
    val subtitle: String,
    val emoji: String,
    val accent: Color,
    val mapX: Float,
    val mapY: Float,
    val lat: Double?,
    val lng: Double?,
    val badge: String,
    val isPulsing: Boolean = false,
    val isSelfLive: Boolean = false,
    val isMemberPin: Boolean = false,
    val isSpotPin: Boolean = false,
    val isAvoidPin: Boolean = false,
    val shortLabel: String = "",
    val memberUserId: String = "",
    val memberName: String = "",
    val memberAvatarChoice: String = "",
    val memberPhotoUrl: String? = null
)

internal data class MapPinCluster(
    val id: String,
    val centerLat: Double,
    val centerLng: Double,
    val pins: List<MapPinNode>
) {
    val isCluster: Boolean get() = pins.size > 1
    val singlePin: MapPinNode? get() = if (pins.size == 1) pins.first() else null
}

internal data class PlaceSearchResult(
    val displayName: String,
    val shortName: String,
    val latitude: Double,
    val longitude: Double
)

internal fun pinInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "CR"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts.first().first()}${parts.last().first()}".uppercase()
    }
}

internal fun resolvePinGeoPoint(pin: MapPinNode, anchor: GeoPoint): GeoPoint {
    if (pin.lat != null && pin.lng != null) {
        return GeoPoint(pin.lat, pin.lng)
    }
    val offsetLat = (pin.mapY - 0.5f) * 0.024
    val offsetLng = (pin.mapX - 0.5f) * 0.024
    return GeoPoint(anchor.latitude + offsetLat, anchor.longitude + offsetLng)
}

/**
 * Pure Web Mercator pixel coordinate conversion for zoom-aware clustering (unit-testable).
 */
internal fun latLngToWorldPixel(lat: Double, lng: Double, zoomLevel: Double): Pair<Double, Double> {
    val clampedLat = lat.coerceIn(-85.0511, 85.0511)
    val worldSize = 256.0 * 2.0.pow(zoomLevel)
    val x = (lng + 180.0) / 360.0 * worldSize
    val rad = clampedLat * PI / 180.0
    val mercN = ln(tan(rad) + 1.0 / cos(rad))
    val y = (1.0 - mercN / PI) / 2.0 * worldSize
    return x to y
}

/**
 * Pure deterministic clustering helper that groups overlapping map pins at the given zoom level.
 * Pins with explicit lat/lng or anchor-offset positions within [thresholdPx] screen pixels merge
 * into a single [MapPinCluster].
 */
internal fun clusterMapPins(
    pins: List<MapPinNode>,
    anchorLat: Double,
    anchorLng: Double,
    zoomLevel: Double,
    thresholdPx: Double = 46.0
): List<MapPinCluster> {
    if (pins.isEmpty()) return emptyList()
    data class Projected(val pin: MapPinNode, val lat: Double, val lng: Double, val px: Double, val py: Double)
    val projected = pins.map { pin ->
        val lat = pin.lat ?: (anchorLat + (pin.mapY - 0.5f) * 0.024)
        val lng = pin.lng ?: (anchorLng + (pin.mapX - 0.5f) * 0.024)
        val (px, py) = latLngToWorldPixel(lat, lng, zoomLevel)
        Projected(pin, lat, lng, px, py)
    }

    val visited = BooleanArray(projected.size)
    val clusters = mutableListOf<MapPinCluster>()
    for (i in projected.indices) {
        if (visited[i]) continue
        visited[i] = true
        val seed = projected[i]
        val members = mutableListOf(seed)
        for (j in i + 1 until projected.size) {
            if (visited[j]) continue
            val candidate = projected[j]
            val dist = hypot(candidate.px - seed.px, candidate.py - seed.py)
            if (dist <= thresholdPx) {
                visited[j] = true
                members += candidate
            }
        }
        val avgLat = members.map { it.lat }.average()
        val avgLng = members.map { it.lng }.average()
        val clusterId = if (members.size == 1) {
            members.first().pin.id
        } else {
            "cluster_" + members.map { it.pin.id }.sorted().joinToString("_")
        }
        clusters += MapPinCluster(
            id = clusterId,
            centerLat = avgLat,
            centerLng = avgLng,
            pins = members.map { it.pin }
        )
    }
    return clusters
}

internal object CrewMapTileSources {
    /**
     * Free, zero-API-key OpenStreetMap street tiles.
     * Styled softly for Sunny and dark for Midnight via [buildSunnyTileColorFilter] / [buildMidnightTileColorFilter].
     */
    val openStreetMap: OnlineTileSourceBase = TileSourceFactory.MAPNIK

    const val ATTRIBUTION = "© OpenStreetMap contributors"

    /**
     * Gently desaturates and lifts raw OSM tiles toward a bright warm cream so streets,
     * parks, and water feel airy and crisp while keeping road names easy to read.
     */
    fun buildSunnyTileColorFilter(): ColorMatrixColorFilter {
        val sat = ColorMatrix().apply { setSaturation(0.64f) }
        val softWarmLift = ColorMatrix(
            floatArrayOf(
                0.90f, 0f, 0f, 0f, 28f,
                0f, 0.89f, 0f, 0f, 25f,
                0f, 0f, 0.87f, 0f, 21f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        sat.postConcat(softWarmLift)
        return ColorMatrixColorFilter(sat)
    }

    /**
     * Desaturates and cleanly inverts OSM tiles into a balanced cool dark palette for Midnight theme
     * with lifted road and label brightness for easier night-time scanning.
     */
    fun buildMidnightTileColorFilter(): ColorMatrixColorFilter {
        val sat = ColorMatrix().apply { setSaturation(0.42f) }
        val darkInvert = ColorMatrix(
            floatArrayOf(
                -0.80f, 0f, 0f, 0f, 224f,
                0f, -0.80f, 0f, 0f, 226f,
                0f, 0f, -0.76f, 0f, 234f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        sat.postConcat(darkInvert)
        return ColorMatrixColorFilter(sat)
    }
}

/**
 * Politely preloads a compact bounding box around [center] into OSMDroid's local cacheDir SQLite store.
 * Keeps request count small (current zoom only) and silently ignores offline errors.
 */
internal fun preloadNearbyTiles(
    mapView: MapView,
    center: GeoPoint,
    zoomLevel: Int
) {
    runCatching {
        val onlineSource = mapView.tileProvider.tileSource as? OnlineTileSourceBase ?: return
        if (!onlineSource.tileSourcePolicy.acceptsBulkDownload()) return
        val safeZoom = zoomLevel.coerceIn(13, 16)
        val delta = when (safeZoom) {
            13 -> 0.028
            14 -> 0.015
            15 -> 0.008
            else -> 0.005
        }
        val box = BoundingBox(
            center.latitude + delta,
            center.longitude + delta,
            center.latitude - delta,
            center.longitude - delta
        )
        val cacheManager = CacheManager(mapView)
        cacheManager.downloadAreaAsyncNoUI(
            mapView.context.applicationContext,
            box,
            safeZoom,
            safeZoom,
            object : CacheManager.CacheManagerCallback {
                override fun onTaskComplete() = Unit
                override fun onTaskFailed(errors: Int) = Unit
                override fun updateProgress(
                    progress: Int,
                    currentZoomLevel: Int,
                    zoomMin: Int,
                    zoomMax: Int
                ) = Unit
                override fun downloadStarted() = Unit
                override fun setPossibleTilesInArea(total: Int) = Unit
            }
        )
    }
}

private val placeSearchHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()
}

@Volatile
private var lastNominatimRequestAtMs: Long = 0L

/**
 * Searches real places using OpenStreetMap Nominatim (HTTPS, zero API keys, polite User-Agent,
 * max 1 request/sec) with Android [Geocoder] fallback when Nominatim is unreachable.
 */
internal suspend fun searchPlacesForSpot(
    context: Context,
    query: String
): List<PlaceSearchResult> = withContext(Dispatchers.IO) {
    val clean = query.trim()
    if (clean.length < 2) return@withContext emptyList()
    val now = System.currentTimeMillis()
    val elapsed = now - lastNominatimRequestAtMs
    if (elapsed < 1000L) {
        kotlinx.coroutines.delay(1000L - elapsed)
    }
    lastNominatimRequestAtMs = System.currentTimeMillis()

    val nominatimResults = runCatching {
        val encoded = URLEncoder.encode(clean, "UTF-8")
        val req = Request.Builder()
            .url("https://nominatim.openstreetmap.org/search?format=json&limit=5&addressdetails=1&q=$encoded")
            .header("User-Agent", "${context.packageName}/CrewPin (spot-search)")
            .build()
        placeSearchHttpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use emptyList()
            val raw = resp.body?.string().orEmpty()
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val lat = obj.optString("lat").toDoubleOrNull() ?: continue
                    val lng = obj.optString("lon").toDoubleOrNull() ?: continue
                    val display = obj.optString("display_name").trim()
                    if (display.isBlank()) continue
                    val shortName = obj.optString("name").trim()
                        .ifBlank { display.substringBefore(',').trim() }
                    add(
                        PlaceSearchResult(
                            displayName = display,
                            shortName = shortName.take(64),
                            latitude = lat,
                            longitude = lng
                        )
                    )
                }
            }
        }
    }.getOrNull().orEmpty()

    if (nominatimResults.isNotEmpty()) return@withContext nominatimResults

    // Fallback to platform Geocoder if available
    runCatching {
        if (!Geocoder.isPresent()) return@runCatching emptyList()
        val geocoder = Geocoder(context, Locale.getDefault())
        @Suppress("DEPRECATION")
        val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            null
        } else {
            geocoder.getFromLocationName(clean, 5)
        }
        addresses.orEmpty().mapNotNull { addr ->
            val name = addr.featureName?.takeIf { it.isNotBlank() }
                ?: addr.getAddressLine(0)?.substringBefore(',')?.trim()
                ?: return@mapNotNull null
            val display = addr.getAddressLine(0)?.takeIf { it.isNotBlank() } ?: name
            PlaceSearchResult(
                displayName = display,
                shortName = name.take(64),
                latitude = addr.latitude,
                longitude = addr.longitude
            )
        }
    }.getOrDefault(emptyList())
}

// --- Custom Crisp Map Pin Drawables ---

internal fun createMyLocationDotDrawable(
    context: Context,
    primaryColor: Color
): Drawable {
    val density = context.resources.displayMetrics.density
    val sizePx = (44 * density).toInt()
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f

    // Translucent accuracy halo
    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = primaryColor.copy(alpha = 0.20f).toArgb()
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, 20f * density, haloPaint)

    // White ring shadow
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
        setShadowLayer(3f * density, 0f, 1.5f * density, android.graphics.Color.argb(60, 43, 37, 64))
    }
    canvas.drawCircle(cx, cy, 10.5f * density, borderPaint)

    // Crisp inner location dot
    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = primaryColor.toArgb()
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, 7.2f * density, dotPaint)

    return BitmapDrawable(context.resources, bitmap)
}

internal fun createCrewAvatarPinDrawable(
    context: Context,
    initials: String,
    accentColor: Color,
    isSelected: Boolean,
    isPulsing: Boolean,
    photoBitmap: Bitmap? = null
): Drawable {
    val density = context.resources.displayMetrics.density
    val baseDp = if (isSelected) 46f else 38f
    val haloExtra = if (isPulsing) 12f else 6f
    val totalDp = baseDp + haloExtra
    val sizePx = (totalDp * density).toInt()
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val radius = (baseDp / 2f) * density

    if (isPulsing) {
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor.copy(alpha = 0.24f).toArgb()
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, radius + 5f * density, haloPaint)
    }

    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
        setShadowLayer(4f * density, 0f, 2f * density, android.graphics.Color.argb(72, 43, 37, 64))
    }
    canvas.drawCircle(cx, cy, radius, ringPaint)

    val innerRadius = radius - (if (isSelected) 3.5f else 2.8f) * density
    if (photoBitmap != null && !photoBitmap.isRecycled) {
        val circular = clipCircularBitmap(photoBitmap, (innerRadius * 2).toInt().coerceAtLeast(16))
        if (circular != null) {
            canvas.drawBitmap(circular, cx - innerRadius, cy - innerRadius, Paint(Paint.ANTI_ALIAS_FLAG))
        } else {
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor.toArgb()
                style = Paint.Style.FILL
            }
            canvas.drawCircle(cx, cy, innerRadius, fillPaint)
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                textAlign = Paint.Align.CENTER
                textSize = (if (isSelected) 13.5f else 11.5f) * density
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val textBounds = Rect()
            val label = initials.take(2).ifBlank { "CR" }
            textPaint.getTextBounds(label, 0, label.length, textBounds)
            canvas.drawText(label, cx, cy - textBounds.exactCenterY(), textPaint)
        }
    } else {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor.toArgb()
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, innerRadius, fillPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = (if (isSelected) 13.5f else 11.5f) * density
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val textBounds = Rect()
        val label = initials.take(2).ifBlank { "CR" }
        textPaint.getTextBounds(label, 0, label.length, textBounds)
        canvas.drawText(label, cx, cy - textBounds.exactCenterY(), textPaint)
    }

    return BitmapDrawable(context.resources, bitmap)
}

internal fun createClusterPinDrawable(
    context: Context,
    count: Int,
    primaryColor: Color,
    hasMember: Boolean,
    memberAccent: Color
): Drawable {
    val density = context.resources.displayMetrics.density
    val sizePx = (52 * density).toInt()
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f

    // Outer soft glow ring
    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = (if (hasMember) primaryColor else memberAccent).copy(alpha = 0.22f).toArgb()
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, 24f * density, haloPaint)

    // White border circle with elevation shadow
    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
        setShadowLayer(4f * density, 0f, 2f * density, android.graphics.Color.argb(80, 43, 37, 64))
    }
    canvas.drawCircle(cx, cy, 19.5f * density, ringPaint)

    // Inner purple pill circle
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = primaryColor.toArgb()
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, 16.5f * density, fillPaint)

    val label = if (count > 99) "99+" else count.toString()
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textAlign = Paint.Align.CENTER
        textSize = 13.5f * density
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bounds = Rect()
    textPaint.getTextBounds(label, 0, label.length, bounds)
    canvas.drawText(label, cx, cy - bounds.exactCenterY(), textPaint)

    return BitmapDrawable(context.resources, bitmap)
}

internal fun createSpotOrMemoryPinDrawable(
    context: Context,
    accentColor: Color,
    isSelected: Boolean,
    isSpot: Boolean
): Drawable {
    val density = context.resources.displayMetrics.density
    val baseDp = if (isSelected) 36f else 28f
    val sizePx = ((baseDp + 8f) * density).toInt()
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val radius = (baseDp / 2f) * density

    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
        setShadowLayer(3.5f * density, 0f, 1.5f * density, android.graphics.Color.argb(72, 43, 37, 64))
    }
    canvas.drawCircle(cx, cy, radius, ringPaint)

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColor.toArgb()
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, radius - 2.6f * density, fillPaint)

    // Small crisp inner dot for visual clarity
    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, (if (isSpot) 3.8f else 3.2f) * density, dotPaint)

    return BitmapDrawable(context.resources, bitmap)
}

internal fun createDroppedPinDrawable(
    context: Context,
    pinColor: Color
): Drawable {
    val density = context.resources.displayMetrics.density
    val widthPx = (36 * density).toInt()
    val heightPx = (44 * density).toInt()
    val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = widthPx / 2f
    val cy = 16f * density
    val radius = 12f * density

    val path = Path().apply {
        moveTo(cx, heightPx - 3f * density)
        quadTo(cx - radius * 0.9f, cy + radius * 1.1f, cx - radius, cy)
        addArc(RectF(cx - radius, cy - radius, cx + radius, cy + radius), 180f, 180f)
        quadTo(cx + radius * 0.9f, cy + radius * 1.1f, cx, heightPx - 3f * density)
        close()
    }
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = pinColor.toArgb()
        style = Paint.Style.FILL
        setShadowLayer(3f * density, 0f, 1.5f * density, android.graphics.Color.argb(80, 43, 37, 64))
    }
    canvas.drawPath(path, paint)

    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 2.4f * density
    }
    canvas.drawPath(path, strokePaint)

    val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, 4.5f * density, centerPaint)

    return BitmapDrawable(context.resources, bitmap)
}

private fun clipCircularBitmap(source: Bitmap, targetPx: Int): Bitmap? {
    if (source.isRecycled || targetPx <= 0) return null
    return runCatching {
        val softwareSource = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && source.config == Bitmap.Config.HARDWARE) {
            source.copy(Bitmap.Config.ARGB_8888, false) ?: return@runCatching null
        } else {
            source
        }
        val scaled = Bitmap.createScaledBitmap(softwareSource, targetPx, targetPx, true)
        val out = Bitmap.createBitmap(targetPx, targetPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = Rect(0, 0, targetPx, targetPx)
        canvas.drawARGB(0, 0, 0, 0)
        canvas.drawCircle(targetPx / 2f, targetPx / 2f, targetPx / 2f, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(scaled, rect, rect, paint)
        out
    }.getOrNull()
}
