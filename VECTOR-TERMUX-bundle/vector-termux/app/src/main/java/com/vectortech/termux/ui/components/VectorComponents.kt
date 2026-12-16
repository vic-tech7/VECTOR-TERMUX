package com.vectortech.termux.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vectortech.termux.ui.theme.VectorColors

/**
 * A bordered panel — the atomic container of the whole UI. Subtle inner stroke + faint
 * top-edge gradient gives the "neon-lit" feel without being noisy.
 */
@Composable
fun VectorPanel(
    modifier: Modifier = Modifier,
    accent: Color = VectorColors.NeonCyan,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(VectorColors.BgPanel)
            .border(BorderStroke(1.dp, VectorColors.StrokeSubtle), RoundedCornerShape(18.dp))
            .padding(16.dp),
        content = content,
    )
}

/** Gradient headline used at the top of every screen. */
@Composable
fun VectorScreenHeader(title: String, subtitle: String) {
    Column {
        Text(
            title,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = VectorColors.TextPrimary,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = VectorColors.TextSecondary,
        )
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier
                .height(2.dp)
                .width(64.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(VectorColors.NeonCyan, VectorColors.NeonViolet)
                    )
                )
        )
    }
}

/** A pill-shaped neon button. */
@Composable
fun VectorNeonButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accent: Color = VectorColors.NeonCyan,
) {
    val bg = if (enabled) accent.copy(alpha = 0.14f) else VectorColors.BgPanelAlt
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = bg,
            contentColor = accent,
        ),
        border = BorderStroke(1.dp, if (enabled) accent.copy(alpha = 0.6f) else VectorColors.StrokeSubtle),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = if (enabled) accent else VectorColors.TextDim)
    }
}

/** A row in a list — icon + title + subtitle + optional trailing value. */
@Composable
fun VectorListItem(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    trailing: String? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .let { if (onClick != null) it.background(VectorColors.BgPanelAlt.copy(alpha = 0.4f)) else it }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(VectorColors.BgPanelAlt)
                .border(BorderStroke(1.dp, VectorColors.StrokeSubtle), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) { icon() }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = VectorColors.TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = VectorColors.TextSecondary)
        }
        if (trailing != null) {
            Text(trailing, style = MaterialTheme.typography.labelSmall, color = VectorColors.TextDim)
        }
    }
}

/** Small label tag (e.g. "OK", "main", "v1.0.0"). */
@Composable
fun VectorTag(text: String, accent: Color = VectorColors.NeonCyan) {
    Box(
        Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(BorderStroke(1.dp, accent.copy(alpha = 0.45f)), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = accent)
    }
}
