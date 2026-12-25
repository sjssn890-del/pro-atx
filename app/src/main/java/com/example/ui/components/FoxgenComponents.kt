package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ReplyMode
import com.example.ui.theme.FoxEmerald
import com.example.ui.theme.FoxEmeraldBg
import com.example.ui.theme.FoxGold
import com.example.ui.theme.FoxGoldBright
import com.example.ui.theme.FoxGoldDeep
import com.example.ui.theme.FoxRose
import com.example.ui.theme.FoxRoseBg
import com.example.ui.theme.FoxViolet
import com.example.ui.theme.FoxVioletGlow
import com.example.ui.theme.GlassCardFill
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid

@Composable
fun ObsidianAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val bgColor = MaterialTheme.colorScheme.background
    val violetAlpha = if (isDark) 0.24f else 0.11f
    val goldAlpha = if (isDark) 0.14f else 0.09f
    val bottomAlpha = if (isDark) 0.16f else 0.07f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            FoxVioletGlow.copy(alpha = violetAlpha),
                            FoxVioletGlow.copy(alpha = violetAlpha * 0.35f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.18f, size.height * 0.10f),
                        radius = size.maxDimension * 0.55f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            FoxGold.copy(alpha = goldAlpha),
                            FoxGold.copy(alpha = goldAlpha * 0.3f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.22f),
                        radius = size.maxDimension * 0.45f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            FoxViolet.copy(alpha = bottomAlpha),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.50f, size.height * 0.96f),
                        radius = size.maxDimension * 0.50f
                    )
                )
            },
        content = content
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    accentGlow: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val shape = RoundedCornerShape(cornerRadius)
    val borderBrush = if (accentGlow) {
        Brush.linearGradient(
            listOf(
                FoxGold.copy(alpha = if (isDark) 0.58f else 0.72f),
                FoxViolet.copy(alpha = if (isDark) 0.55f else 0.55f),
                FoxGoldDeep.copy(alpha = 0.38f)
            )
        )
    } else {
        Brush.linearGradient(listOf(borderColor, borderColor.copy(alpha = 0.45f)))
    }
    val fillBrush = if (isDark) {
        Brush.verticalGradient(listOf(ObsidianElevated.copy(alpha = 0.88f), GlassCardFill))
    } else {
        Brush.verticalGradient(
            listOf(
                MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.92f)
            )
        )
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(fillBrush)
            .border(1.dp, borderBrush, shape)
            .padding(contentPadding)
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
fun GoldGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    icon: ImageVector? = null,
    testTag: String? = null
) {
    val tagModifier = if (testTag != null) modifier.testTag(testTag) else modifier
    val disabledBg = MaterialTheme.colorScheme.surfaceVariant
    val disabledFg = MaterialTheme.colorScheme.onSurfaceVariant
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        modifier = tagModifier
            .fillMaxWidth()
            .height(54.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = disabledBg
        ),
        contentPadding = PaddingValues(0.dp)
    ) {
        val bgBrush = if (enabled) {
            Brush.horizontalGradient(listOf(FoxGoldDeep, FoxGold, FoxGoldBright))
        } else {
            Brush.horizontalGradient(listOf(disabledBg, disabledBg))
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgBrush, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = ObsidianVoid,
                    strokeWidth = 2.5.dp
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (enabled) ObsidianVoid else disabledFg,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = if (enabled) ObsidianVoid else disabledFg
                    )
                }
            }
        }
    }
}

@Composable
fun ReplyModeSegmentedPicker(
    selectedMode: ReplyMode,
    onSelectMode: (ReplyMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (isDark) ObsidianVoid.copy(alpha = 0.72f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ReplyMode.entries.forEach { mode ->
                val selected = mode == selectedMode
                val activeBrush = when (mode) {
                    ReplyMode.AUTO -> Brush.horizontalGradient(listOf(FoxGoldDeep, FoxGold))
                    ReplyMode.DRAFT -> Brush.horizontalGradient(listOf(FoxVioletGlow, FoxViolet))
                    ReplyMode.PAUSED -> Brush.horizontalGradient(listOf(Color(0xFF475569), Color(0xFF64748B)))
                }
                val textColor = if (selected) {
                    if (mode == ReplyMode.AUTO) ObsidianVoid else Color.White
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .then(
                            if (selected) Modifier.background(activeBrush)
                            else Modifier.background(Color.Transparent)
                        )
                        .clickable { onSelectMode(mode) }
                        .padding(vertical = 10.dp)
                        .testTag("reply_mode_${mode.key}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.labelAr,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                        ),
                        color = textColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    activeColor: Color = FoxEmerald,
    activeBg: Color = FoxEmeraldBg,
    inactiveColor: Color = FoxRose,
    inactiveBg: Color = FoxRoseBg
) {
    val isDark = LocalIsDarkTheme.current
    val fg = if (active) activeColor else inactiveColor
    val bg = if (isDark) {
        if (active) activeBg else inactiveBg
    } else {
        fg.copy(alpha = 0.14f)
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (isDark) fg else fg.copy(alpha = 0.95f)
            )
        }
    }
}

@Composable
fun FoxgenTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    supportingText: String? = null
) {
    val isDark = LocalIsDarkTheme.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium
            )
        },
        placeholder = {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
            )
        },
        leadingIcon = if (leadingIcon != null) {
            {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else null,
        supportingText = if (!supportingText.isNullOrBlank()) {
            {
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else null,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            cursorColor = MaterialTheme.colorScheme.primary,
            focusedContainerColor = if (isDark) ObsidianVoid.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = if (isDark) ObsidianVoid.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainerLow
        )
    )
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(FoxVioletGlow.copy(alpha = 0.28f), FoxGold.copy(alpha = 0.18f))
                            )
                        )
                        .border(1.dp, FoxViolet.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun FeedbackToastBanner(
    banner: Pair<Boolean, String>?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = banner != null,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = modifier
    ) {
        if (banner != null) {
            val (isSuccess, message) = banner
            val accent = if (isSuccess) FoxEmerald else FoxRose
            val bg = if (LocalIsDarkTheme.current) {
                if (isSuccess) FoxEmeraldBg else FoxRoseBg
            } else {
                MaterialTheme.colorScheme.surface
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(16.dp),
                color = bg.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "إغلاق التنبيه",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
