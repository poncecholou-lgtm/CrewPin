package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.CrewTheme
import com.example.ui.theme.crewCardShadow

@Composable
fun EarlyDevNoticeDialog(
    onDismiss: () -> Unit
) {
    val tokens = CrewTheme.tokens
    val cardShape = RoundedCornerShape(tokens.cardRadius)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .crewCardShadow(cardShape, tokens)
                .testTag("early_dev_notice_dialog"),
            shape = cardShape,
            color = if (tokens.isSunny) tokens.card else MaterialTheme.colorScheme.surfaceContainerHigh,
            border = if (tokens.isSunny) {
                BorderStroke(1.dp, tokens.borderSubtle)
            } else {
                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(
                            if (tokens.isSunny) tokens.softAccent
                            else MaterialTheme.colorScheme.primaryContainer
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Construction,
                        contentDescription = "Early development notice",
                        tint = if (tokens.isSunny) tokens.accentText else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Text(
                    text = "Welcome to CrewPin",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "This app is still in early development. Many new features, improvements, and fixes are coming soon.",
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(tokens.tileRadius),
                    color = if (tokens.isSunny) tokens.cardAlt else MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NoticeBulletRow(
                            icon = Icons.Outlined.AutoAwesome,
                            text = "New social, music, and crew features are actively being built and added."
                        )
                        NoticeBulletRow(
                            icon = Icons.Outlined.Info,
                            text = "Some parts (like Music and Spotify sync) may change or have minor bugs along the way."
                        )
                    }
                }

                Button(
                    onClick = onDismiss,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (tokens.isSunny) tokens.primary else MaterialTheme.colorScheme.primary,
                        contentColor = if (tokens.isSunny) tokens.onPrimary else MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("early_dev_notice_got_it_button")
                ) {
                    Text(
                        text = "Got it, let's explore",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun NoticeBulletRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    val tokens = CrewTheme.tokens
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (tokens.isSunny) tokens.accentText else MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp)
        )
        Text(
            text = text,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSurface
        )
    }
}
