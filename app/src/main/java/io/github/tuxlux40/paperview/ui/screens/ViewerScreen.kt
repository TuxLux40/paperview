package io.github.tuxlux40.paperview.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tuxlux40.paperview.core.DocumentFormat
import io.github.tuxlux40.paperview.core.LoadedDocument
import io.github.tuxlux40.paperview.core.RendererRegistry
import io.github.tuxlux40.paperview.core.ThemeMode
import io.github.tuxlux40.paperview.core.ViewerState
import io.github.tuxlux40.paperview.ui.components.FormatPillBadge
import io.github.tuxlux40.paperview.ui.components.PaperIcons
import io.github.tuxlux40.paperview.ui.components.ViewerOptionsSheet
import io.github.tuxlux40.paperview.ui.theme.PvAmber
import io.github.tuxlux40.paperview.ui.theme.PvPrimary

@Composable
fun ViewerScreen(
    document: LoadedDocument,
    state: ViewerState,
    isDark: Boolean,
    themeMode: ThemeMode,
    onBack: () -> Unit,
    onStateChange: (ViewerState) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onWordWrapChange: (Boolean) -> Unit,
    onLineNumbersChange: (Boolean) -> Unit,
    onMonoFontChange: (Boolean) -> Unit,
    appLanguage: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    // Manual format override so any file can be opened, for example, in the log viewer.
    var formatOverrideId by remember(document) { mutableStateOf<String?>(null) }
    val activeFormat = formatOverrideId?.let { RendererRegistry.findById(it)?.format } ?: document.format
    val activeDocument = remember(document, activeFormat.id) {
        if (activeFormat.id == document.format.id) document else document.copy(format = activeFormat)
    }
    val renderer = remember(activeFormat.id) {
        RendererRegistry.findById(activeFormat.id) ?: RendererRegistry.fallback()
    }
    var showOptionsSheet by remember { mutableStateOf(false) }
    var showJsConfirmDialog by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(state.searchVisible) {
        if (state.searchVisible) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    val handleJsToggleRequest = {
        if (state.jsEnabled) {
            onStateChange(state.copy(jsEnabled = false))
        } else {
            showJsConfirmDialog = true
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // PaperView document bar: back button, file name with format pill, view actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TopBarCircleButton(
                icon = PaperIcons.ArrowBack,
                contentDescription = stringResource(R.string.back),
                onClick = onBack
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = document.displayName(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    FormatSwitcher(
                        current = activeFormat,
                        detected = document.format,
                        onSelect = { chosen ->
                            formatOverrideId = if (chosen.id == document.format.id) null else chosen.id
                            onStateChange(state.copy(showRaw = false, matchCount = 0, activeMatchIndex = 0))
                        }
                    )
                }
                Text(
                    text = stringResource(R.string.document_meta, document.lineCount, document.formattedSize(), document.charsetName),
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(6.dp))

            if (document.format.capabilities.supportsRawToggle) {
                TopBarCircleButton(
                    icon = if (state.showRaw) PaperIcons.Eye else PaperIcons.Code,
                    contentDescription = if (state.showRaw) stringResource(R.string.show_preview) else stringResource(R.string.show_source),
                    highlighted = state.showRaw,
                    onClick = { onStateChange(state.copy(showRaw = !state.showRaw, matchCount = 0, activeMatchIndex = 0)) }
                )
                Spacer(Modifier.width(6.dp))
            }

            if (document.format.capabilities.supportsSearch) {
                TopBarCircleButton(
                    icon = PaperIcons.Search,
                    contentDescription = stringResource(R.string.search),
                    highlighted = state.searchVisible,
                    onClick = {
                        val next = !state.searchVisible
                        onStateChange(
                            state.copy(
                                searchVisible = next,
                                searchQuery = if (next) state.searchQuery else "",
                                matchCount = if (next) state.matchCount else 0,
                                activeMatchIndex = 0
                            )
                        )
                    }
                )
                Spacer(Modifier.width(6.dp))
            }

            TopBarCircleButton(
                icon = PaperIcons.Sliders,
                contentDescription = stringResource(R.string.display_options),
                onClick = { showOptionsSheet = true }
            )
        }

        // Collapsible inline search bar
        AnimatedVisibility(visible = state.searchVisible) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = PaperIcons.Search,
                    contentDescription = null,
                    tint = PvPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (state.searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(R.string.search_placeholder),
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                        )
                    }
                    BasicTextField(
                        value = state.searchQuery,
                        onValueChange = { q ->
                            onStateChange(state.copy(searchQuery = q, activeMatchIndex = 0))
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(PvPrimary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                if (state.matchCount > 0) {
                                    onStateChange(
                                        state.copy(
                                            activeMatchIndex = (state.activeMatchIndex + 1) % state.matchCount,
                                            searchNavigationTick = state.searchNavigationTick + 1,
                                            searchNextDirection = true
                                        )
                                    )
                                }
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(searchFocusRequester)
                    )
                }

                if (state.searchQuery.isNotEmpty()) {
                    Text(
                        text = if (state.matchCount == 0) "0" else "${state.activeMatchIndex + 1}/${state.matchCount}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (state.matchCount == 0) MaterialTheme.colorScheme.onSurfaceVariant else PvPrimary,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    MiniIconButton(
                        icon = PaperIcons.ChevronUp,
                        enabled = state.matchCount > 0,
                        onClick = {
                            val nextIdx = if (state.activeMatchIndex - 1 < 0) state.matchCount - 1 else state.activeMatchIndex - 1
                            onStateChange(
                                state.copy(
                                    activeMatchIndex = nextIdx,
                                    searchNavigationTick = state.searchNavigationTick + 1,
                                    searchNextDirection = false
                                )
                            )
                        }
                    )
                    MiniIconButton(
                        icon = PaperIcons.ChevronDown,
                        enabled = state.matchCount > 0,
                        onClick = {
                            onStateChange(
                                state.copy(
                                    activeMatchIndex = (state.activeMatchIndex + 1) % state.matchCount,
                                    searchNavigationTick = state.searchNavigationTick + 1,
                                    searchNextDirection = true
                                )
                            )
                        }
                    )
                }
                MiniIconButton(
                    icon = PaperIcons.Close,
                    enabled = true,
                    onClick = {
                        onStateChange(
                            state.copy(
                                searchVisible = false,
                                searchQuery = "",
                                matchCount = 0,
                                activeMatchIndex = 0
                            )
                        )
                    }
                )
            }
        }

        if (document.truncated) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PvAmber.copy(alpha = 0.16f))
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text(
                    text = stringResource(R.string.truncated_notice),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline, thickness = 1.dp)

        // Active modular renderer
        renderer.Content(
            document = activeDocument,
            state = state,
            isDark = isDark,
            onMatchCountChanged = { count ->
                if (count != state.matchCount) {
                    val clamped = if (count == 0) 0 else state.activeMatchIndex.coerceIn(0, count - 1)
                    onStateChange(state.copy(matchCount = count, activeMatchIndex = clamped))
                }
            },
            onJsToggleRequest = handleJsToggleRequest,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )
    }

    if (showOptionsSheet) {
        ViewerOptionsSheet(
            format = activeFormat,
            state = state,
            themeMode = themeMode,
            onDismiss = { showOptionsSheet = false },
            onFontScaleChange = { scale ->
                onFontScaleChange(scale)
                onStateChange(state.copy(fontScale = scale))
            },
            onThemeModeChange = onThemeModeChange,
            onWordWrapChange = { wrap ->
                onWordWrapChange(wrap)
                onStateChange(state.copy(wordWrap = wrap))
            },
            onLineNumbersChange = { nums ->
                onLineNumbersChange(nums)
                onStateChange(state.copy(showLineNumbers = nums))
            },
            onMonoFontChange = { mono ->
                onMonoFontChange(mono)
                onStateChange(state.copy(useMonospace = mono))
            },
            onJsToggleRequest = handleJsToggleRequest,
            appLanguage = appLanguage,
            onLanguageChange = onLanguageChange
        )
    }

    if (showJsConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showJsConfirmDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(text = stringResource(R.string.js_enable_title), fontWeight = FontWeight.ExtraBold)
            },
            text = {
                Text(
                    text = stringResource(R.string.js_enable_message),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showJsConfirmDialog = false
                    onStateChange(state.copy(jsEnabled = true))
                }) {
                    Text(stringResource(R.string.enable), color = PvPrimary, fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showJsConfirmDialog = false }) {
                    Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun TopBarCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    val bg = if (highlighted) PvPrimary else MaterialTheme.colorScheme.surface
    val tint = if (highlighted) Color.White else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, if (highlighted) PvPrimary else MaterialTheme.colorScheme.outline, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun MiniIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun formatChoiceLabel(format: DocumentFormat): String = when (format.id) {
    "txt" -> stringResource(R.string.format_choice_text)
    "syslog" -> stringResource(R.string.format_choice_log)
    else -> stringResource(format.displayNameRes)
}

/** Localized file name, with a fallback for shared text or files without a display name. */
@Composable
private fun LoadedDocument.displayName(): String = when {
    fileName.isNotBlank() && fileName != "Dokument" -> fileName
    isInlineText -> stringResource(R.string.shared_text_name, format.extensions.firstOrNull() ?: "txt")
    else -> stringResource(R.string.untitled_document)
}

/** Tappable format pill in the document bar. Opens a menu to switch the viewer manually. */
@Composable
private fun FormatSwitcher(
    current: DocumentFormat,
    detected: DocumentFormat,
    onSelect: (DocumentFormat) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClickLabel = stringResource(R.string.switch_format)) { expanded = true }
        ) {
            FormatPillBadge(
                label = "${current.badge} ▾",
                accent = current.accentColor
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Text(
                text = stringResource(R.string.view_as),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
            RendererRegistry.displayOrderedFormats().forEach { format ->
                val selected = format.id == current.id
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FormatPillBadge(label = format.badge, accent = format.accentColor)
                            Text(
                                text = formatChoiceLabel(format).let { label ->
                                    if (format.id == detected.id) stringResource(R.string.format_detected_suffix, label) else label
                                },
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) PvPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelect(format)
                    }
                )
            }
        }
    }
}
