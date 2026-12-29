package io.github.tuxlux40.paperview.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import io.github.tuxlux40.paperview.R
import io.github.tuxlux40.paperview.core.AppLanguage
import io.github.tuxlux40.paperview.ui.components.LanguageDialog
import io.github.tuxlux40.paperview.ui.components.LanguagePill
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import io.github.tuxlux40.paperview.core.DefaultAppSettings
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tuxlux40.paperview.BuildConfig
import io.github.tuxlux40.paperview.core.DocumentFormat
import io.github.tuxlux40.paperview.core.RecentDocument
import io.github.tuxlux40.paperview.core.RendererRegistry
import io.github.tuxlux40.paperview.core.formatByteSize
import io.github.tuxlux40.paperview.ui.components.FormatIconChip
import io.github.tuxlux40.paperview.ui.components.FormatPillBadge
import io.github.tuxlux40.paperview.ui.components.PaperIcons
import io.github.tuxlux40.paperview.ui.components.PaperLogo
import io.github.tuxlux40.paperview.ui.theme.PvEmerald
import io.github.tuxlux40.paperview.ui.theme.PvEmeraldLight
import io.github.tuxlux40.paperview.ui.theme.PvPrimary


@Composable
fun HomeScreen(
    isDark: Boolean,
    recentDocs: List<RecentDocument>,
    appLanguage: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onToggleTheme: () -> Unit,
    onPickFile: () -> Unit,
    onOpenRecent: (RecentDocument) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onClearRecents: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formats = RendererRegistry.displayOrderedFormats()
    val hairline = MaterialTheme.colorScheme.outline
    var showLanguageDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Brand bar: mark, wordmark and theme toggle, closed by a hairline
        item(key = "brand_bar") {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PaperLogo(size = 32.dp, isDark = isDark)
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = stringResource(R.string.home_tagline),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                    LanguagePill(
                        language = appLanguage,
                        onClick = { showLanguageDialog = true }
                    )
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, hairline, RoundedCornerShape(12.dp))
                            .clickable(onClick = onToggleTheme),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isDark) PaperIcons.Sun else PaperIcons.Moon,
                            contentDescription = stringResource(R.string.toggle_theme),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = hairline)
            }
        }

        // Primary surface: open a document
        item(key = "open_document") {
            OpenDocumentCard(
                isDark = isDark,
                formats = formats,
                onClick = onPickFile
            )
        }

        // Recent files
        item(key = "recents") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel(
                    text = stringResource(R.string.recently_opened),
                    trailing = if (recentDocs.isNotEmpty()) {
                        {
                            Text(
                                text = stringResource(R.string.clear),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onClearRecents)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    } else null
                )
                RecentFilesList(
                    recentDocs = recentDocs,
                    onOpenRecent = onOpenRecent,
                    onRemoveRecent = onRemoveRecent
                )
            }
        }

        // Supported formats as a compact two-column grid
        item(key = "formats") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel(text = stringResource(R.string.supported_formats), count = formats.size)
                FormatGrid(formats = formats, onClick = onPickFile)
            }
        }

        item(key = "default_hint") {
            DefaultHandlerHintCard(isDark = isDark)
        }

        item(key = "footer") {
            Text(
                text = stringResource(R.string.footer_info, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 12.dp),
                textAlign = TextAlign.Center
            )
        }
    }

    if (showLanguageDialog) {
        LanguageDialog(
            current = appLanguage,
            onSelect = { language ->
                onLanguageChange(language)
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false }
        )
    }
}

@Composable
private fun SectionLabel(
    text: String,
    count: Int? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(14.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.primary)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (count != null) {
            Spacer(Modifier.width(6.dp))
            Text(
                text = count.toString(),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.weight(1f))
        trailing?.invoke()
    }
}

@Composable
private fun OpenDocumentCard(
    isDark: Boolean,
    formats: List<DocumentFormat>,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    val gradient = if (isDark) {
        listOf(Color(0xFF0B1530), Color(0xFF111318), Color(0xFF111318))
    } else {
        listOf(Color(0xFFE8F0FE), Color(0xFFF5F8FF), Color(0xFFFFFFFF))
    }
    val borderColor = if (isDark) Color(0xFF1E3A8A).copy(alpha = 0.7f) else Color(0xFFBFDBFE)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(gradient, start = Offset.Zero, end = Offset(900f, 700f)))
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isDark) PvPrimary.copy(alpha = 0.28f) else PvPrimary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = PaperIcons.FileText,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.open_document),
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.open_document_hint),
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(PvPrimary)
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = PaperIcons.Plus,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.choose_file),
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            formats.forEach { fmt ->
                FormatPillBadge(label = fmt.badge, accent = fmt.accentColor)
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(R.string.offline_badge),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RecentFilesList(
    recentDocs: List<RecentDocument>,
    onOpenRecent: (RecentDocument) -> Unit,
    onRemoveRecent: (String) -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
    ) {
        if (recentDocs.isEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = PaperIcons.Clock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.no_recent_files),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            recentDocs.forEachIndexed { index, item ->
                val format = RendererRegistry.findById(item.formatId)?.format ?: DocumentFormat.PlainText
                if (index > 0) {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.padding(start = 60.dp)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenRecent(item) }
                        .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FormatIconChip(format = format, size = 36.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.fileName.ifBlankOrLegacyDocument { stringResource(R.string.untitled_document) },
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formatByteSize(item.sizeBytes),
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    FormatPillBadge(label = format.badge, accent = format.accentColor)
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable { onRemoveRecent(item.uriString) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = PaperIcons.Close,
                            contentDescription = stringResource(R.string.remove),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FormatGrid(
    formats: List<DocumentFormat>,
    onClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        formats.chunked(2).forEach { rowFormats ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowFormats.forEach { fmt ->
                    FormatTile(format = fmt, onClick = onClick, modifier = Modifier.weight(1f))
                }
                if (rowFormats.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun FormatTile(
    format: DocumentFormat,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            FormatIconChip(format = format, size = 34.dp)
            FormatPillBadge(label = format.badge, accent = format.accentColor)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(format.displayNameRes),
            style = MaterialTheme.typography.titleMedium,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = stringResource(format.descriptionRes),
            style = MaterialTheme.typography.bodyMedium,
            fontSize = 11.5.sp,
            lineHeight = 15.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DefaultHandlerHintCard(isDark: Boolean) {
    val accent = if (isDark) PvEmeraldLight else PvEmerald
    val shape = RoundedCornerShape(16.dp)
    val context = LocalContext.current
    var showDialog by remember { mutableStateOf(false) }
    var openFailed by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(accent.copy(alpha = if (isDark) 0.08f else 0.07f))
            .border(1.dp, accent.copy(alpha = 0.28f), shape)
            .clickable { openFailed = false; showDialog = true }
            .padding(14.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = PaperIcons.Shield,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(17.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.default_app_title),
                style = MaterialTheme.typography.titleMedium,
                fontSize = 13.5.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.default_app_hint),
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.default_app_title), fontWeight = FontWeight.ExtraBold) },
            text = {
                Column {
                    Text(
                        text = stringResource(R.string.default_app_explanation),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.default_app_tip),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (openFailed) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.default_app_open_failed),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val result = DefaultAppSettings.open(context)
                    if (result == DefaultAppSettings.Result.FAILED) {
                        openFailed = true
                    } else {
                        showDialog = false
                    }
                }) {
                    Text(stringResource(R.string.open_app_settings), color = PvPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text(stringResource(R.string.close), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

/** Shows [fallback] for blank names and for the legacy German placeholder stored by v0.4.0. */
@Composable
private inline fun String.ifBlankOrLegacyDocument(fallback: () -> String): String =
    if (isBlank() || this == LEGACY_UNTITLED) fallback() else this

private const val LEGACY_UNTITLED = "Dokument"
