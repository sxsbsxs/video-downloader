package com.sxsbsxs.biliandyt.ui.screens

import com.sxsbsxs.biliandyt.ui.components.GlassCard
import com.sxsbsxs.biliandyt.ui.theme.PillShape
import com.sxsbsxs.biliandyt.ui.theme.AppShapes
import com.sxsbsxs.biliandyt.ui.theme.Dimens
import com.sxsbsxs.biliandyt.ui.theme.AuroraIcons
import com.sxsbsxs.biliandyt.ui.theme.aurora
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sxsbsxs.biliandyt.ui.theme.AppThemeMode
import com.sxsbsxs.biliandyt.ui.theme.AccentAmber
import com.sxsbsxs.biliandyt.ui.theme.AccentCoral
import com.sxsbsxs.biliandyt.ui.theme.AccentForest
import com.sxsbsxs.biliandyt.ui.theme.AccentIndigo
import com.sxsbsxs.biliandyt.ui.theme.AccentSakura
import com.sxsbsxs.biliandyt.ui.theme.AccentTeal
import com.sxsbsxs.biliandyt.ui.theme.AccentViolet
import com.sxsbsxs.biliandyt.ui.theme.AuroraCyan
import com.sxsbsxs.biliandyt.ui.theme.AuroraSurfaceHigh
import com.sxsbsxs.biliandyt.ui.theme.AuroraVoid

@Composable
internal fun SettingsAppearancePage(
    context: android.content.Context,
    themeMode: AppThemeMode,
    onThemeChange: (AppThemeMode) -> Unit,
    dynamicColor: Boolean,
    onDynamicColorChange: (Boolean) -> Unit,
    accent: Color?,
    onAccentChange: (Color?) -> Unit
) {
    val colors = MaterialTheme.aurora
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val dynamicColorActive = dynamicColor &&
        supportsDynamicColor &&
        themeMode != AppThemeMode.OLED

    SettingsGroup("主题模式", sectionId = "appearance.theme") {
        FlowRowCompat {
            listOf(
                AppThemeMode.DARK to "Aurora 深色",
                AppThemeMode.OLED to "纯黑 OLED",
                AppThemeMode.SYSTEM to "跟随系统",
                AppThemeMode.LIGHT to "浅色"
            ).forEach { (mode, label) ->
                ThemePreviewCard(
                    mode = mode,
                    label = label,
                    selected = themeMode == mode,
                    onClick = { onThemeChange(mode) }
                )
            }
        }
    }

    SettingsGroup("动态取色", sectionId = "appearance.dynamic") {
        val detail = when {
            dynamicColorActive -> "已使用系统壁纸颜色；手动强调色暂时停用。"
            dynamicColor && themeMode == AppThemeMode.OLED ->
                "纯黑 OLED 主题不应用动态取色；当前仍可选择强调色。"
            dynamicColor && !supportsDynamicColor ->
                "当前 Android 版本不支持动态取色；手动强调色仍可用。"
            else -> "默认关闭。开启后使用系统壁纸颜色，并暂时停用手动强调色。"
        }
        SettingsSwitchRow(
            title = "跟随系统壁纸颜色",
            detail = detail,
            checked = dynamicColor,
            onCheckedChange = onDynamicColorChange
        )
    }

    SettingsGroup("强调色", sectionId = "appearance.accent") {
        Text(
            if (dynamicColorActive) {
                "系统壁纸配色已接管强调色；手动选择暂时停用。"
            } else {
                "选择应用强调色；会与极光青柔和融合。"
            },
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val options = listOf(
                Triple("极光青 · 默认", null, AuroraCyan),
                Triple("樱花粉", AccentSakura, AccentSakura),
                Triple("珊瑚红", AccentCoral, AccentCoral),
                Triple("琥珀", AccentAmber, AccentAmber),
                Triple("森林绿", AccentForest, AccentForest),
                Triple("青绿", AccentTeal, AccentTeal),
                Triple("靛蓝", AccentIndigo, AccentIndigo),
                Triple("紫罗兰", AccentViolet, AccentViolet)
            )
            options.forEach { (label, value, swatch) ->
                val selected = !dynamicColorActive &&
                    (if (value == null) accent == null else accent == value)
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .alpha(if (dynamicColorActive) 0.45f else 1f)
                        .then(
                            if (selected) Modifier.shadow(
                                elevation = 10.dp,
                                shape = CircleShape,
                                clip = false,
                                ambientColor = swatch.copy(alpha = 0.55f),
                                spotColor = swatch.copy(alpha = 0.40f)
                            ) else Modifier
                        )
                        .clip(CircleShape)
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) colors.textPrimary else colors.glassBorderSoft,
                            shape = CircleShape
                        )
                        .clickable(enabled = !dynamicColorActive) { onAccentChange(value) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(swatch),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                Icons.Outlined.Check,
                                contentDescription = label,
                                tint = Color(0xFF04171A),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewCard(
    mode: AppThemeMode,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.aurora
    val previewShape = RoundedCornerShape(12.dp)
    val previewBrush = when (mode) {
        AppThemeMode.DARK -> Brush.linearGradient(
            listOf(Color(0xFF0A0C10), Color(0xFF141F28), Color(0xFF0E1A20))
        )
        AppThemeMode.OLED -> Brush.linearGradient(
            listOf(Color(0xFF000000), Color(0xFF07090D), Color(0xFF000000))
        )
        AppThemeMode.LIGHT -> Brush.linearGradient(
            listOf(Color(0xFFF8F9FF), Color(0xFFE4EEF1), Color(0xFFF1F6F8))
        )
        AppThemeMode.SYSTEM -> Brush.linearGradient(
            listOf(Color(0xFFF4F7FA), Color(0xFF9AA9B2), Color(0xFF0A0C10))
        )
    }
    val previewAccent = when (mode) {
        AppThemeMode.LIGHT -> Color(0xFF1C7E8C)
        AppThemeMode.SYSTEM -> Color(0xFF7CCBD6)
        else -> AuroraCyan
    }
    val previewText = when (mode) {
        AppThemeMode.LIGHT, AppThemeMode.SYSTEM -> Color(0xCC162028)
        else -> Color(0xCCE8EEF6)
    }
    GlassCard(
        modifier = Modifier.width(154.dp),
        shape = RoundedCornerShape(18.dp),
        selected = selected,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(previewShape)
                    .background(previewBrush)
                    .border(1.dp, Color.White.copy(alpha = 0.10f), previewShape)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 10.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(previewAccent.copy(alpha = 0.24f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        AuroraIcons.SparkFilled,
                        contentDescription = null,
                        tint = previewAccent,
                        modifier = Modifier.size(11.dp)
                    )
                }
                Column(
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 38.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        Modifier.width(58.dp).height(5.dp).clip(PillShape)
                            .background(previewText)
                    )
                    Box(
                        Modifier.width(38.dp).height(4.dp).clip(PillShape)
                            .background(previewText.copy(alpha = 0.45f))
                    )
                    Box(
                        Modifier.width(46.dp).height(8.dp).clip(PillShape)
                            .background(previewAccent)
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) colors.accent else colors.textSecondary,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1
                )
                if (selected) {
                    Icon(
                        AuroraIcons.Check,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}
