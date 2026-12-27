package com.sxsbsxs.biliandyt.ui.screens

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sxsbsxs.biliandyt.ui.theme.AppThemeMode
import com.sxsbsxs.biliandyt.ui.theme.AccentAmber
import com.sxsbsxs.biliandyt.ui.theme.AccentCoral
import com.sxsbsxs.biliandyt.ui.theme.AccentForest
import com.sxsbsxs.biliandyt.ui.theme.AccentIndigo
import com.sxsbsxs.biliandyt.ui.theme.AccentSakura
import com.sxsbsxs.biliandyt.ui.theme.AccentSky
import com.sxsbsxs.biliandyt.ui.theme.AccentTeal
import com.sxsbsxs.biliandyt.ui.theme.AccentViolet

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
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val dynamicColorActive = dynamicColor &&
        supportsDynamicColor &&
        themeMode != AppThemeMode.OLED

    SettingsGroup("主题模式") {
        FlowRowCompat {
            listOf(
                AppThemeMode.LIGHT to "浅色",
                AppThemeMode.DARK to "深色",
                AppThemeMode.OLED to "纯黑 OLED",
                AppThemeMode.SYSTEM to "跟随系统"
            ).forEach { (mode, label) ->
                AppearanceChoiceChip(
                    selected = themeMode == mode,
                    onClick = { onThemeChange(mode) },
                    label = { Text(label) }
                )
            }
        }
    }

    SettingsGroup("动态取色") {
        val detail = when {
            dynamicColorActive -> "已使用系统壁纸颜色；手动强调色暂时停用。"
            dynamicColor && themeMode == AppThemeMode.OLED ->
                "纯黑 OLED 主题不应用动态取色；当前仍可选择强调色。"
            dynamicColor && !supportsDynamicColor ->
                "当前 Android 版本不支持动态取色；手动强调色仍可用。"
            else -> "开启后使用系统壁纸颜色，并暂时停用手动强调色。"
        }
        SettingsSwitchRow(
            title = "跟随系统壁纸颜色",
            detail = detail,
            checked = dynamicColor,
            onCheckedChange = onDynamicColorChange
        )
    }

    var checkClipboard by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(
            context.getSharedPreferences("home_prefs", android.content.Context.MODE_PRIVATE)
                .getBoolean("check_clipboard", true)
        )
    }
    SettingsGroup("首页行为") {
        SettingsSwitchRow(
            "首页检测剪贴板链接",
            "检测到剪贴板链接时提示填入。",
            checkClipboard
        ) { enabled ->
            checkClipboard = enabled
            context.getSharedPreferences("home_prefs", android.content.Context.MODE_PRIVATE)
                .edit().putBoolean("check_clipboard", enabled).apply()
        }
    }

    SettingsGroup("强调色") {
        Text(
            if (dynamicColorActive) {
                "系统壁纸配色已接管强调色；手动选择暂时停用。"
            } else {
                "选择应用强调色。"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.alpha(if (dynamicColorActive) 0.78f else 1f)
        )
        FlowRowCompat {
            val options = listOf(
                Triple("科技蓝 · 默认", null, "蓝"),
                Triple("樱花粉", AccentSakura, "樱"),
                Triple("珊瑚红", AccentCoral, "珊"),
                Triple("琥珀橙", AccentAmber, "橙"),
                Triple("森林绿", AccentForest, "绿"),
                Triple("青绿", AccentTeal, "青"),
                Triple("靛蓝", AccentIndigo, "靛"),
                Triple("紫罗兰", AccentViolet, "紫")
            )
            options.forEach { (label, color, _) ->
                val swatch = color ?: AccentSky
                val selected = !dynamicColorActive &&
                    (if (color == null) accent == null else accent == color)
                AppearanceChoiceChip(
                    selected = selected,
                    enabled = !dynamicColorActive,
                    modifier = Modifier.alpha(if (dynamicColorActive) 0.48f else 1f),
                    onClick = { onAccentChange(color) },
                    label = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Surface(
                                modifier = Modifier.size(14.dp),
                                shape = RoundedCornerShape(999.dp),
                                color = swatch
                            ) {}
                            Text(label)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun AppearanceChoiceChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f),
        disabledLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f)
    )
    FilterChip(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = colors,
        border = null,
        leadingIcon = if (selected) {
            {
                androidx.compose.material3.Icon(
                    Icons.Outlined.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        } else null,
        label = label
    )
}
