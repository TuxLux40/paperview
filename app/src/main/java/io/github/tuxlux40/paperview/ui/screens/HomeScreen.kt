package io.github.tuxlux40.paperview.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tuxlux40.paperview.core.DocumentFormat
import io.github.tuxlux40.paperview.core.RecentDocument
import io.github.tuxlux40.paperview.core.RendererRegistry
import io.github.tuxlux40.paperview.core.formatByteSize
import io.github.tuxlux40.paperview.ui.components.FormatIconChip
import io.github.tuxlux40.paperview.ui.components.FormatPillBadge
import io.github.tuxlux40.paperview.ui.components.PaperIcons
import io.github.tuxlux40.paperview.ui.components.PaperLogo
import io.github.tuxlux40.paperview.ui.theme.PaperBlue
import io.github.tuxlux40.paperview.ui.theme.PaperPink

@Composable
fun HomeScreen(
    isDark: Boolean,
    recentDocs: List<RecentDocument>,
    onToggleTheme: () -> Unit,
    onPickFile: () -> Unit,
    onOpenRecent: (RecentDocument) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onClearRecents: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formats = RendererRegistry.displayOrderedFormats()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Minimal PaperKnife+-style header
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PaperLogo(size = 20.dp, isDark = isDark)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "PaperView",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "+",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = PaperPink
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        .clickable(onClick = onToggleTheme),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isDark) PaperIcons.Sun else PaperIcons.Moon,
                        contentDescription = "Theme umschalten",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Signature inverted PaperKnife+ HeroCard
        item(key = "hero") {
            HeroOpenCard(
                isDark = isDark,
                formatBadges = formats.joinToString(" · ") { it.badge },
                onClick = onPickFile
            )
        }

        // Compact Recent Activity card
        item(key = "recents") {
            RecentActivityCard(
                recentDocs = recentDocs,
                onOpenRecent = onOpenRecent,
                onRemoveRecent = onRemoveRecent,
                onClearRecents = onClearRecents
            )
        }

        // Formats section label
        item(key = "formats_label") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(PaperPink)
                )
                Text(
                    text = "FORMATE",
                    style = MaterialTheme.typography.labelSmall,
                    color = PaperPink
                )
                Text(
                    text = "${formats.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Format rows from central RendererRegistry
        item(key = "formats_list") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                formats.forEach { fmt ->
                    FormatInfoCard(format = fmt, onClick = onPickFile)
                }
            }
        }

        // Compact Default-App & Offline Privacy card
        item(key = "default_hint") {
            DefaultHandlerHintCard()
        }

        item(key = "footer") {
            Text(
                text = "PaperView 0.1.0 · 100 % offline · Keine Berechtigungen",
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 12.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
private fun HeroOpenCard(
    isDark: Boolean,
    formatBadges: String,
    onClick: () -> Unit
) {
    val containerColor = if (isDark) Color.White else Color(0xFF121212)
    val textColor = if (isDark) Color(0xFF111111) else Color.White
    val subColor = if (isDark) Color(0xFF52525B) else Color(0xFFA1A1AA)
    val chipBg = if (isDark) Color(0x14000000) else Color(0x1FFFFFFF)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(172.dp)
            .shadow(
                elevation = 14.dp,
                shape = RoundedCornerShape(28.dp),
                spotColor = PaperPink.copy(alpha = 0.18f),
                ambientColor = PaperPink.copy(alpha = 0.08f)
            )
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = if (isDark) {
                            listOf(Color.White, Color.White, PaperPink.copy(alpha = 0.14f))
                        } else {
                            listOf(Color(0xFF121212), Color(0xFF151214), PaperPink.copy(alpha = 0.25f))
                        },
                        start = Offset(0f, 1000f),
                        end = Offset(1000f, 0f)
                    )
                )
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(chipBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = PaperIcons.FileText,
                        contentDescription = null,
                        tint = textColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(PaperPink)
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "ÖFFNEN",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    )
                }
            }

            Column(modifier = Modifier.align(Alignment.BottomStart)) {
                Text(
                    text = "Datei öffnen",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    color = textColor,
                    letterSpacing = (-0.7).sp,
                    lineHeight = 32.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "$formatBadges · 100 % OFFLINE",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = subColor,
                    letterSpacing = 0.7.sp
                )
            }
        }
    }
}

@Composable
private fun RecentActivityCard(
    recentDocs: List<RecentDocument>,
    onOpenRecent: (RecentDocument) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onClearRecents: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = PaperIcons.Clock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "ZULETZT GEÖFFNET",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (recentDocs.isNotEmpty()) {
                Text(
                    text = "Leeren",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = PaperPink,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onClearRecents)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        if (recentDocs.isEmpty()) {
            Text(
                text = "NOCH KEINE DATEIEN GEÖFFNET",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.padding(vertical = 4.dp)
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                recentDocs.forEach { item ->
                    val format = RendererRegistry.findById(item.formatId)?.format ?: DocumentFormat.PlainText
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.background)
                            .clickable { onOpenRecent(item) }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FormatIconChip(format = format, size = 36.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.fileName,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${format.badge} · ${formatByteSize(item.sizeBytes)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable { onRemoveRecent(item.uriString) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = PaperIcons.Close,
                                contentDescription = "Entfernen",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FormatInfoCard(
    format: DocumentFormat,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FormatIconChip(format = format, size = 42.dp)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = format.displayName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = format.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(10.dp))
        FormatPillBadge(label = format.badge, accent = format.accentColor)
    }
}

@Composable
private fun DefaultHandlerHintCard() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(PaperBlue.copy(alpha = 0.10f))
            .border(1.dp, PaperBlue.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(PaperBlue.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = PaperIcons.Shield,
                contentDescription = null,
                tint = PaperBlue,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Als Standard-App nutzen",
                style = MaterialTheme.typography.titleMedium,
                fontSize = 13.5.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Öffne im Dateimanager eine .txt-, .md- oder .html-Datei, wähle PaperView und tippe auf „Immer“.",
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
