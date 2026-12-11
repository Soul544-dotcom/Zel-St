package com.zelagentic.studio.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Navigation destinations of the single activity. */
sealed interface ZelRoute {
    data object Projects : ZelRoute
    data object Canvas : ZelRoute
    data object CommandCenter : ZelRoute
    data class WebView(val url: String, val html: String? = null) : ZelRoute
}

/** Deep space gradient used as the background of every screen. */
@Composable
fun ZelBackground(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(ZelBackground, Color(0xFF0D1424), ZelBackground)
                )
            )
    ) {
        content()
    }
}

/** Neon top bar with an optional back action and trailing actions. */
@Composable
fun ZelTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (onBack != null) {
            TextButton(onClick = onBack) {
                Text("‹ Back", color = ZelNeonGreen, fontWeight = FontWeight.Bold)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = ZelTextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            if (subtitle != null) {
                Text(text = subtitle, color = ZelTextMuted, fontSize = 11.sp)
            }
        }
        actions()
    }
}

/** Card with a glowing neon border used across the whole app. */
@Composable
fun GlowCard(
    modifier: Modifier = Modifier,
    borderColor: Color = ZelViolet,
    containerColor: Color = ZelSurface,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.65f))
    ) {
        Column(modifier = Modifier.padding(14.dp), content = content)
    }
}

/** Primary neon action button. */
@Composable
fun NeonButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = ZelNeonGreen,
    contentColor: Color = Color.Black,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.30f),
            disabledContentColor = contentColor.copy(alpha = 0.60f)
        )
    ) {
        Text(text = text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

/** Secondary, low emphasis action. */
@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentColor: Color = ZelTextMuted
) {
    TextButton(onClick = onClick, modifier = modifier) {
        Text(text = text, color = contentColor, fontSize = 12.sp)
    }
}

/** Small uppercase section label. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        modifier = modifier,
        color = ZelTextMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp
    )
}

/** Coloured pill describing a runtime status. */
@Composable
fun StatusPill(status: String, modifier: Modifier = Modifier) {
    val color = when (status) {
        "DONE" -> ZelNeonGreen
        "ERROR" -> ZelDanger
        "FETCHING", "THINKING" -> ZelGold
        else -> ZelTextMuted
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(text = status, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

/** Themed text field. */
@Composable
fun ZelTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(text = label) },
        singleLine = singleLine && minLines <= 1,
        minLines = minLines,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ZelNeonGreen,
            unfocusedBorderColor = ZelOutline,
            focusedLabelColor = ZelNeonGreen,
            unfocusedLabelColor = ZelTextMuted,
            cursorColor = ZelNeonGreen
        )
    )
}

/** Placeholder shown when a list has no content yet. */
@Composable
fun EmptyState(title: String, message: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = title, color = ZelTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = message, color = ZelTextMuted, fontSize = 12.sp)
    }
}

/** Selectable rounded chip used for filters and quick actions. */
@Composable
fun ZelChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val background = if (selected) ZelNeonGreen else ZelSurfaceHigh
    val content = if (selected) Color.Black else ZelTextMuted
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(text = text, color = content, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

/** Thin separator used inside the neon cards. */
@Composable
fun ZelDivider(modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(ZelOutline.copy(alpha = 0.7f))
    )
}

/** Fixed size square badge used for node counters. */
@Composable
fun ZelBadge(value: String, color: Color = ZelNeonGreen, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(26.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center
    ) {
        Text(text = value, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

/** Placeholder kept so the unused-width helper stays available to screens. */
@Composable
fun SpacerWidth(width: Int) {
    Spacer(modifier = Modifier.width(width.dp))
}
