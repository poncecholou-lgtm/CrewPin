package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.PickWheelChoiceDoc
import com.example.ui.theme.CrewTheme
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

internal const val MAX_PICK_WHEEL_CHOICES_PER_TAB = 12
private const val MAX_CHOICE_LABEL_LENGTH = 60
private const val MAX_CHOICE_EMOJI_LENGTH = 12

private data class PickTabDef(val key: String, val title: String)

private val pickTabs = listOf(
    PickTabDef(key = "eat", title = "What to eat?"),
    PickTabDef(key = "do", title = "What to do?")
)

internal fun selectedSectorIndex(rotationDegrees: Float, sectorCount: Int): Int {
    if (sectorCount <= 0) return 0
    val sweep = 360f / sectorCount
    val normalized = ((360f - (rotationDegrees % 360f)) % 360f)
    return floor(normalized / sweep).toInt().coerceIn(0, sectorCount - 1)
}

/** Animated "Pick for us" decision wheel using crew-owned Firestore entries. */
@Composable
fun CrewPickForUsDialog(
    choices: List<PickWheelChoiceDoc> = emptyList(),
    onAddChoice: (tab: String, label: String, emoji: String) -> Unit = { _, _, _ -> },
    onEditChoice: (id: String, label: String, emoji: String) -> Unit = { _, _, _ -> },
    onDeleteChoice: (id: String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val tokens = CrewTheme.tokens
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val reduceMotion = rememberReduceMotion()

    var tabIndex by remember { mutableIntStateOf(0) }
    var isSpinning by remember { mutableStateOf(false) }
    var resultIndex by remember { mutableStateOf<Int?>(null) }
    var showManageDialog by remember { mutableStateOf(false) }
    var showEditorDialog by remember { mutableStateOf(false) }
    var editingChoice by remember { mutableStateOf<PickWheelChoiceDoc?>(null) }

    val rotation = remember { Animatable(0f) }
    val labelPaint = remember {
        android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
        }
    }

    val activeTab = pickTabs[tabIndex]
    val tabChoices = remember(choices, activeTab.key) {
        choices.filter { it.tab == activeTab.key }
    }
    val canAddMore = tabChoices.size < MAX_PICK_WHEEL_CHOICES_PER_TAB
    val canSpin = !isSpinning && tabChoices.size >= 2
    val pickedChoice = resultIndex?.let { tabChoices.getOrNull(it) }

    val sliceColors = remember(tokens) {
        listOf(
            tokens.primary,
            tokens.tileYellow.background,
            tokens.softAccent,
            tokens.tileMint.background,
            tokens.tilePurple.background,
            tokens.tilePink.background
        )
    }
    val labelTextColorArgb = tokens.text.toArgb()

    CrewCenteredDialog(
        onDismiss = onDismiss,
        testTag = "pick_for_us_dialog"
    ) { dismiss ->
        Text(
            text = "Pick for us",
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = tokens.text
        )
        Text(
            text = "Can't decide? Spin your crew's choices.",
            fontSize = 12.sp,
            color = tokens.muted,
            modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            pickTabs.forEachIndexed { index, tab ->
                val selected = index == tabIndex
                Surface(
                    onClick = {
                        if (!isSpinning && !selected) {
                            tabIndex = index
                            resultIndex = null
                            scope.launch { rotation.snapTo(0f) }
                        }
                    },
                    enabled = !isSpinning,
                    shape = CircleShape,
                    color = if (selected) tokens.softAccent else tokens.card,
                    border = BorderStroke(1.dp, if (selected) tokens.primary else tokens.border),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("pick_pack_$index")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    ) {
                        Text(
                            text = tab.title,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) tokens.accentText else tokens.muted
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier.size(204.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .size(204.dp)
                    .semantics {
                        contentDescription = if (tabChoices.isEmpty()) {
                            "Empty decision wheel"
                        } else {
                            "Decision wheel with ${tabChoices.size} choices"
                        }
                    }
            ) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension / 2f - 4.dp.toPx()
                val wheelTopLeft = Offset(center.x - radius, center.y - radius)
                val wheelSize = Size(radius * 2f, radius * 2f)
                val count = tabChoices.size

                drawCircle(
                    color = tokens.border,
                    radius = radius + 3.dp.toPx(),
                    center = center
                )

                if (count == 0) {
                    drawCircle(color = tokens.background, radius = radius, center = center)
                } else if (count == 1) {
                    val only = tabChoices[0]
                    drawCircle(color = sliceColors[0], radius = radius, center = center)
                    val display = only.emoji.ifBlank { only.label.take(10) }
                    labelPaint.color = labelTextColorArgb
                    labelPaint.textSize = if (only.emoji.isNotBlank()) 24.sp.toPx() else 13.sp.toPx()
                    val offset = (labelPaint.ascent() + labelPaint.descent()) / 2f
                    drawContext.canvas.nativeCanvas.drawText(
                        display,
                        center.x,
                        center.y - radius * 0.48f - offset,
                        labelPaint
                    )
                } else {
                    val sweep = 360f / count
                    val gap = if (count <= 8) 2.4f else 1.6f
                    tabChoices.forEachIndexed { index, option ->
                        val start = -90f + index * sweep + rotation.value + gap / 2f
                        drawArc(
                            color = sliceColors[index % sliceColors.size],
                            startAngle = start,
                            sweepAngle = (sweep - gap).coerceAtLeast(1f),
                            useCenter = true,
                            topLeft = wheelTopLeft,
                            size = wheelSize
                        )
                        drawArc(
                            color = tokens.card,
                            startAngle = -90f + index * sweep + rotation.value,
                            sweepAngle = sweep,
                            useCenter = true,
                            topLeft = wheelTopLeft,
                            size = wheelSize,
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                        val labelAngle = Math.toRadians((start + (sweep - gap) / 2f).toDouble())
                        val labelX = center.x + (cos(labelAngle) * radius * 0.64f).toFloat()
                        val labelY = center.y + (sin(labelAngle) * radius * 0.64f).toFloat()
                        val display = option.emoji.ifBlank { option.label.take(6) }
                        labelPaint.color = labelTextColorArgb
                        labelPaint.textSize = if (option.emoji.isNotBlank()) 20.sp.toPx() else 11.sp.toPx()
                        val offset = (labelPaint.ascent() + labelPaint.descent()) / 2f
                        drawContext.canvas.nativeCanvas.drawText(
                            display,
                            labelX,
                            labelY - offset,
                            labelPaint
                        )
                    }
                }
                drawCircle(color = tokens.card, radius = 16.dp.toPx(), center = center)
                drawCircle(color = tokens.primary, radius = 6.dp.toPx(), center = center)
            }

            if (tabChoices.isEmpty()) {
                Button(
                    onClick = {
                        editingChoice = null
                        showEditorDialog = true
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.primary,
                        contentColor = tokens.onPrimary
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("empty_add_wheel_choice_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            } else {
                Surface(
                    shape = CircleShape,
                    color = tokens.card,
                    border = BorderStroke(1.dp, tokens.border),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        CrewIcon(
                            name = "chevron-down",
                            contentDescription = null,
                            tint = tokens.primary,
                            size = 16.dp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = when {
                isSpinning -> "Spinning..."
                pickedChoice != null -> {
                    val prefix = if (pickedChoice.emoji.isNotBlank()) "${pickedChoice.emoji} " else ""
                    "Let's go: $prefix${pickedChoice.label}"
                }
                tabChoices.isEmpty() -> "No choices yet. Add at least 2 to spin."
                tabChoices.size == 1 -> "Add 1 more choice to spin."
                else -> "Ready! Tap Spin the wheel."
            },
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            fontWeight = if (pickedChoice != null) FontWeight.Bold else FontWeight.Medium,
            color = if (pickedChoice != null) tokens.accentText else tokens.muted,
            modifier = Modifier
                .testTag("pick_wheel_result")
                .padding(bottom = 10.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { showManageDialog = true },
                enabled = !isSpinning,
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("manage_wheel_choices_button")
            ) {
                Text(
                    text = "Choices (${tabChoices.size}/$MAX_PICK_WHEEL_CHOICES_PER_TAB)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.accentText
                )
            }
            OutlinedButton(
                onClick = {
                    editingChoice = null
                    showEditorDialog = true
                },
                enabled = !isSpinning && canAddMore,
                shape = CircleShape,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("add_wheel_choice_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        Button(
            onClick = {
                val count = tabChoices.size
                if (isSpinning || count < 2) return@Button
                resultIndex = null
                isSpinning = true
                scope.launch {
                    val sweep = 360f / count
                    val turns = Random.nextInt(4, 7) * 360f
                    val landing = Random.nextInt(0, count * 100) / 100f * sweep
                    val target = rotation.value + turns + landing
                    if (reduceMotion) {
                        rotation.snapTo(target)
                    } else {
                        rotation.animateTo(
                            targetValue = target,
                            animationSpec = tween(
                                durationMillis = 2400,
                                easing = FastOutSlowInEasing
                            )
                        )
                    }
                    resultIndex = selectedSectorIndex(rotation.value, count)
                    isSpinning = false
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            },
            enabled = canSpin,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = tokens.primary,
                contentColor = tokens.onPrimary
            ),
            contentPadding = PaddingValues(vertical = 11.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("pick_wheel_spin_button")
        ) {
            Text("Spin the wheel", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
        TextButton(
            onClick = dismiss,
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text("Close", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = tokens.accentText)
        }
    }

    if (showManageDialog) {
        CrewCenteredDialog(
            onDismiss = { showManageDialog = false },
            testTag = "manage_wheel_choices_dialog"
        ) { dismiss ->
            Text(
                text = activeTab.title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.text
            )
            Text(
                text = "${tabChoices.size}/$MAX_PICK_WHEEL_CHOICES_PER_TAB choices saved for your crew",
                fontSize = 12.sp,
                color = tokens.muted,
                modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
            )
            if (tabChoices.isEmpty()) {
                Text(
                    text = "No choices yet. Add one to get started.",
                    fontSize = 13.sp,
                    color = tokens.muted,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tabChoices.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = tokens.background,
                            border = BorderStroke(1.dp, tokens.borderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (item.emoji.isNotBlank()) "${item.emoji} ${item.label}" else item.label,
                                    fontSize = 13.sp,
                                    color = tokens.text,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        editingChoice = item
                                        showEditorDialog = true
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit choice",
                                        tint = tokens.accentText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        resultIndex = null
                                        onDeleteChoice(item.id)
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete choice",
                                        tint = tokens.liveCoral,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = {
                    editingChoice = null
                    showEditorDialog = true
                },
                enabled = canAddMore,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.primary,
                    contentColor = tokens.onPrimary
                ),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Add choice", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            TextButton(
                onClick = dismiss,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Close", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = tokens.accentText)
            }
        }
    }

    if (showEditorDialog) {
        val current = editingChoice
        var labelDraft by remember(current?.id) { mutableStateOf(current?.label.orEmpty()) }
        var emojiDraft by remember(current?.id) { mutableStateOf(current?.emoji.orEmpty()) }
        val cleanLabel = labelDraft.trim()
        val cleanEmoji = emojiDraft.trim()
        CrewCenteredDialog(
            onDismiss = { showEditorDialog = false },
            testTag = "wheel_choice_editor_dialog"
        ) { dismiss ->
            Text(
                text = if (current == null) "Add choice" else "Edit choice",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.text
            )
            Text(
                text = activeTab.title,
                fontSize = 12.sp,
                color = tokens.muted,
                modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
            )
            OutlinedTextField(
                value = labelDraft,
                onValueChange = { if (it.length <= MAX_CHOICE_LABEL_LENGTH) labelDraft = it },
                label = { Text("Choice", fontSize = 13.sp) },
                singleLine = true,
                supportingText = { Text("${labelDraft.length}/$MAX_CHOICE_LABEL_LENGTH", fontSize = 11.sp) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wheel_choice_label_input")
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = emojiDraft,
                onValueChange = { if (it.length <= MAX_CHOICE_EMOJI_LENGTH) emojiDraft = it },
                label = { Text("Emoji (optional)", fontSize = 13.sp) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wheel_choice_emoji_input")
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = {
                    if (cleanLabel.isNotBlank()) {
                        resultIndex = null
                        if (current == null) {
                            onAddChoice(activeTab.key, cleanLabel, cleanEmoji)
                        } else {
                            onEditChoice(current.id, cleanLabel, cleanEmoji)
                        }
                        dismiss()
                    }
                },
                enabled = cleanLabel.isNotBlank() && (current != null || canAddMore),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.primary,
                    contentColor = tokens.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_wheel_choice_button")
            ) {
                Text("Save", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            TextButton(
                onClick = dismiss,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Cancel", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = tokens.muted)
            }
        }
    }
}
