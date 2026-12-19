package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

data class NavTabDescriptor(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NavigationCustomizerDialog(
    allTabs: List<NavTabDescriptor>,
    currentOrderCsv: String,
    currentStartRoute: String,
    currentShowLabels: Boolean,
    currentHiddenCsv: String,
    onSave: (orderCsv: String, startRoute: String, showLabels: Boolean, hiddenCsv: String) -> Unit,
    onDismiss: () -> Unit
) {
    val defaultOrder = remember(allTabs) { allTabs.map { it.route } }
    val tabByRoute = remember(allTabs) { allTabs.associateBy { it.route } }

    var orderedRoutes by remember(currentOrderCsv) {
        val parsed = currentOrderCsv.split(",").map { it.trim() }.filter { it in tabByRoute }
        val missing = defaultOrder.filterNot { it in parsed }
        mutableStateOf((parsed + missing).distinct())
    }
    var hiddenRoutes by remember(currentHiddenCsv) {
        mutableStateOf(
            currentHiddenCsv.split(",").map { it.trim() }.filter { it in tabByRoute }.toSet()
        )
    }
    var startRoute by remember(currentStartRoute) {
        mutableStateOf(if (currentStartRoute in tabByRoute) currentStartRoute else defaultOrder.first())
    }
    var showLabels by remember(currentShowLabels) { mutableStateOf(currentShowLabels) }

    val visiblePreview = orderedRoutes.filterNot { it in hiddenRoutes }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("navigation_customizer_dialog"),
        title = { Text("Customize Navigation") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live preview strip
                Text("Live Preview", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        visiblePreview.forEach { route ->
                            val tab = tabByRoute[route] ?: return@forEach
                            val isStart = route == startRoute
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isStart) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.padding(horizontal = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label,
                                        tint = if (isStart) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                            .size(18.dp)
                                    )
                                }
                                if (showLabels) {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isStart) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (isStart) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Start tab picker
                Text("Launch Screen", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    orderedRoutes.filterNot { it in hiddenRoutes }.forEach { route ->
                        val tab = tabByRoute[route] ?: return@forEach
                        FilterChip(
                            selected = startRoute == route,
                            onClick = { startRoute = route },
                            label = { Text(tab.label, maxLines = 1) },
                            modifier = Modifier.testTag("nav_start_chip_${tab.label.lowercase()}")
                        )
                    }
                }

                // Toggle compact icon-only labels
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Show tab labels", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Turn off for a minimal icon-only bar",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = showLabels,
                        onCheckedChange = { showLabels = it },
                        modifier = Modifier.testTag("nav_show_labels_switch")
                    )
                }

                // Reorder & hide tabs
                Text(
                    "Tab Order & Visibility",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    orderedRoutes.forEachIndexed { index, route ->
                        val tab = tabByRoute[route] ?: return@forEachIndexed
                        val isHidden = route in hiddenRoutes
                        val isStart = route == startRoute
                        val canHide = !isStart && (visiblePreview.size > 3 || isHidden)

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = null,
                                    tint = if (isHidden) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                    else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isStart) "${tab.label} • Home" else tab.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isStart) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isHidden) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 8.dp)
                                )
                                IconButton(
                                    onClick = {
                                        if (index > 0) {
                                            val copy = orderedRoutes.toMutableList()
                                            val item = copy.removeAt(index)
                                            copy.add(index - 1, item)
                                            orderedRoutes = copy
                                        }
                                    },
                                    enabled = index > 0
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowUpward,
                                        contentDescription = "Move ${tab.label} up",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (index < orderedRoutes.lastIndex) {
                                            val copy = orderedRoutes.toMutableList()
                                            val item = copy.removeAt(index)
                                            copy.add(index + 1, item)
                                            orderedRoutes = copy
                                        }
                                    },
                                    enabled = index < orderedRoutes.lastIndex
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowDownward,
                                        contentDescription = "Move ${tab.label} down",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        hiddenRoutes = if (isHidden) hiddenRoutes - route else hiddenRoutes + route
                                    },
                                    enabled = canHide
                                ) {
                                    Icon(
                                        imageVector = if (isHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (isHidden) "Show ${tab.label}" else "Hide ${tab.label}",
                                        tint = if (isHidden) MaterialTheme.colorScheme.onSurfaceVariant
                                        else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                TextButton(
                    onClick = {
                        orderedRoutes = defaultOrder
                        hiddenRoutes = emptySet()
                        startRoute = defaultOrder.first()
                        showLabels = true
                    },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(" Reset default")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeHidden = hiddenRoutes.filterNot { it == startRoute }.toSet()
                    onSave(
                        orderedRoutes.joinToString(","),
                        startRoute,
                        showLabels,
                        safeHidden.joinToString(",")
                    )
                },
                modifier = Modifier.testTag("save_navigation_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
