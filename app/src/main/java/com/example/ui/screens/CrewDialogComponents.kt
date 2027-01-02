package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.CrewTheme
import kotlinx.coroutines.delay

private const val CREW_DIALOG_ANIM_MS = 200

/**
 * Shared animated dialog shell: one 200 ms fade and scale for open and close.
 * The parent keeps the dialog in composition and removes it when [onDismiss] fires
 * after the close animation finishes.
 */
@Composable
private fun CrewAnimatedDialog(
    onDismiss: () -> Unit,
    alignment: Alignment,
    transformOrigin: TransformOrigin,
    testTag: String,
    content: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit
) {
    val tokens = CrewTheme.tokens
    var started by remember { mutableStateOf(false) }
    var shown by remember { mutableStateOf(false) }
    var dismissInvoked by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        started = true
        shown = true
    }
    LaunchedEffect(shown) {
        if (started && !shown && !dismissInvoked) {
            delay(CREW_DIALOG_ANIM_MS.toLong())
            dismissInvoked = true
            onDismiss()
        }
    }
    val dismiss: () -> Unit = {
        if (shown) {
            shown = false
        }
    }

    val scrimAlpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(CREW_DIALOG_ANIM_MS),
        label = "crew_dialog_scrim"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(CREW_DIALOG_ANIM_MS),
        label = "crew_dialog_alpha"
    )
    val contentScale by animateFloatAsState(
        targetValue = if (shown) 1f else 0.94f,
        animationSpec = tween(CREW_DIALOG_ANIM_MS),
        label = "crew_dialog_scale"
    )

    Dialog(
        onDismissRequest = dismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.overlayScrim.copy(alpha = tokens.overlayScrim.alpha * scrimAlpha))
                .pointerInput(Unit) {
                    detectTapGestures { dismiss() }
                },
            contentAlignment = alignment
        ) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        alpha = contentAlpha
                        scaleX = contentScale
                        scaleY = contentScale
                        this.transformOrigin = transformOrigin
                    }
                    .pointerInput(Unit) {
                        detectTapGestures { /* absorb background dismissal taps */ }
                    }
                    .testTag(testTag)
            ) {
                Column(content = { content(dismiss) })
            }
        }
    }
}

/** Centered white rounded dialog with a 200 ms fade and scale. */
@Composable
fun CrewCenteredDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "crew_centered_dialog",
    content: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit
) {
    val tokens = CrewTheme.tokens
    CrewAnimatedDialog(
        onDismiss = onDismiss,
        alignment = Alignment.Center,
        transformOrigin = TransformOrigin.Center,
        testTag = testTag
    ) { dismiss ->
        Column(
            modifier = modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .padding(horizontal = 24.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(tokens.card)
                .padding(start = 18.dp, end = 18.dp, top = 20.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = { content(dismiss) }
        )
    }
}

/** Bottom sheet with rounded top corners and a 200 ms fade and scale. */
@Composable
fun CrewSheetDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "crew_sheet_dialog",
    content: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit
) {
    val tokens = CrewTheme.tokens
    CrewAnimatedDialog(
        onDismiss = onDismiss,
        alignment = Alignment.BottomCenter,
        transformOrigin = TransformOrigin(0.5f, 1f),
        testTag = testTag
    ) { dismiss ->
        Column(
            modifier = modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp)
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .background(tokens.card)
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 18.dp),
            content = { content(dismiss) }
        )
    }
}

/** Small drag handle shown at the top of bottom sheets. */
@Composable
fun CrewSheetDragHandle(modifier: Modifier = Modifier) {
    val tokens = CrewTheme.tokens
    Box(
        modifier = modifier
            .width(36.dp)
            .height(4.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(tokens.border)
    )
}

/** Compact labelled text field that matches the dialog and sheet forms. */
@Composable
fun CrewFormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = ""
) {
    val tokens = CrewTheme.tokens
    Column(modifier = modifier.fillMaxWidth()) {
        Text(text = label, fontSize = 12.sp, color = tokens.muted)
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.card)
                .border(1.dp, tokens.border, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty() && placeholder.isNotEmpty()) {
                Text(text = placeholder, fontSize = 14.sp, color = tokens.muted.copy(alpha = 0.7f))
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = tokens.text, fontSize = 14.sp),
                cursorBrush = SolidColor(tokens.primary),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
