package io.github.tuxlux40.paperview.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import io.github.tuxlux40.paperview.R
import io.github.tuxlux40.paperview.core.AppLanguage
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tuxlux40.paperview.core.DocumentFormat
import io.github.tuxlux40.paperview.core.ThemeMode
import io.github.tuxlux40.paperview.core.ViewerState
import io.github.tuxlux40.paperview.ui.theme.PvPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ViewerOptionsSheet(
    format: DocumentFormat,
    state: ViewerState,
    themeMode: ThemeMode,
    onDismiss: () -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onWordWrapChange: (Boolean) -> Unit,
    onLineNumbersChange: (Boolean) -> Unit,
    onMonoFontChange: (Boolean) -> Unit,
    onJsToggleRequest: () -> Unit,
    appLanguage: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isRawActive = !format.capabilities.supportsRawToggle || state.showRaw || format.id == "json" || format.id == "syslog"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = stringResource(R.string.options_display),
                style = MaterialTheme.typography.labelSmall,
                color = PvPrimary
            )
            Spacer(Modifier.height(14.dp))

            // Font size stepper
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.font_size),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StepButton(
                        icon = PaperIcons.Minus,
                        contentDescription = stringResource(R.string.smaller),
                        onClick = { onFontScaleChange((state.fontScale - 0.1f).coerceAtLeast(0.75f)) }
                    )
                    Text(
                        text = "${(state.fontScale * 100).toInt()}%",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onFontScaleChange(1.0f) }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                    StepButton(
                        icon = PaperIcons.Plus,
                        contentDescription = stringResource(R.string.larger),
                        onClick = { onFontScaleChange((state.fontScale + 0.1f).coerceAtMost(1.8f)) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Theme selector pills
            Text(
                text = stringResource(R.string.appearance),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ThemeMode.entries.forEach { mode ->
                    val selected = mode == themeMode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) PvPrimary else Color.Transparent)
                            .clickable { onThemeModeChange(mode) }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(mode.labelRes),
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (isRawActive && (format.capabilities.supportsWrapToggle || format.capabilities.supportsLineNumbers || format.capabilities.supportsFontFamilyToggle)) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.options_text_view),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))

                if (format.capabilities.supportsWrapToggle) {
                    OptionSwitchRow(
                        title = stringResource(R.string.word_wrap),
                        subtitle = stringResource(R.string.word_wrap_hint),
                        checked = state.wordWrap,
                        onCheckedChange = onWordWrapChange
                    )
                }
                if (format.capabilities.supportsLineNumbers) {
                    OptionSwitchRow(
                        title = stringResource(R.string.line_numbers),
                        subtitle = stringResource(R.string.line_numbers_hint),
                        checked = state.showLineNumbers,
                        onCheckedChange = onLineNumbersChange
                    )
                }
                if (format.capabilities.supportsFontFamilyToggle) {
                    OptionSwitchRow(
                        title = stringResource(R.string.monospace_font),
                        subtitle = stringResource(R.string.monospace_font_hint),
                        checked = state.useMonospace,
                        onCheckedChange = onMonoFontChange
                    )
                }
            }

            if (format.capabilities.supportsJsToggle && !state.showRaw) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.options_security),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                OptionSwitchRow(
                    title = stringResource(R.string.allow_javascript),
                    subtitle = stringResource(R.string.allow_javascript_hint),
                    checked = state.jsEnabled,
                    onCheckedChange = { onJsToggleRequest() }
                )
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.language),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AppLanguage.entries.forEach { language ->
                    val selected = language == appLanguage
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) PvPrimary else Color.Transparent)
                            .clickable { onLanguageChange(language) }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(language.labelRes),
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun OptionSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = PvPrimary
            )
        )
    }
}
