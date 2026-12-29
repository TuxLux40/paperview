package io.github.tuxlux40.paperview

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import android.content.res.Configuration
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import io.github.tuxlux40.paperview.core.AppLanguage
import io.github.tuxlux40.paperview.core.AppLocale
import io.github.tuxlux40.paperview.core.AppPreferences
import io.github.tuxlux40.paperview.core.LoadFailure
import io.github.tuxlux40.paperview.core.DocumentLoader
import io.github.tuxlux40.paperview.core.LoadResult
import io.github.tuxlux40.paperview.core.LoadedDocument
import io.github.tuxlux40.paperview.core.RecentDocument
import io.github.tuxlux40.paperview.core.ThemeMode
import io.github.tuxlux40.paperview.core.ViewerState
import io.github.tuxlux40.paperview.ui.screens.HomeScreen
import io.github.tuxlux40.paperview.ui.screens.ViewerScreen
import io.github.tuxlux40.paperview.ui.theme.PvPrimary
import io.github.tuxlux40.paperview.ui.theme.PaperViewTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private lateinit var prefs: AppPreferences

    private var themeMode by mutableStateOf(ThemeMode.SYSTEM)
    private var appLanguage by mutableStateOf(AppLanguage.DEFAULT)
    private var recentDocs by mutableStateOf<List<RecentDocument>>(emptyList())
    private var activeDocument by mutableStateOf<LoadedDocument?>(null)
    private var viewerState by mutableStateOf(ViewerState())
    private var isLoading by mutableStateOf(false)
    private var errorDialog by mutableStateOf<LoadResult.Failure?>(null)

    private val openDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            tryPersistReadPermission(uri)
            openUri(uri, hintMimeType = null)
        }
    }

    override fun attachBaseContext(newBase: Context) {
        // Remember the device locale before overriding it, so the System option can restore it.
        AppLocale.captureSystemLocale(newBase)
        val language = AppPreferences(newBase).appLanguage
        super.attachBaseContext(AppLocale.wrap(newBase, language))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = AppPreferences(this)
        themeMode = prefs.themeMode
        appLanguage = prefs.appLanguage
        recentDocs = prefs.getRecentDocuments()
        viewerState = defaultViewerState()

        handleIncomingIntent(intent)

        setContent {
            // Localized context and configuration make stringResource() follow the in-app
            // language immediately, without recreating the activity or losing the open document.
            val localizedContext = remember(appLanguage) { AppLocale.wrap(this, appLanguage) }
            val localizedConfiguration = remember(localizedContext) {
                Configuration(localizedContext.resources.configuration)
            }
            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedConfiguration
            ) {
            PaperViewRoot()
            }
        }
    }

    @Composable
    private fun PaperViewRoot() {
            val systemDark = isSystemInDarkTheme()
            val isDark = when (themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            LaunchedEffect(isDark) {
                val style = if (isDark) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            PaperViewTheme(darkTheme = isDark) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val doc = activeDocument
                    when {
                        isLoading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    CircularProgressIndicator(color = PvPrimary)
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        text = stringResource(R.string.loading_document),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        doc != null -> {
                            ViewerScreen(
                                document = doc,
                                state = viewerState,
                                isDark = isDark,
                                themeMode = themeMode,
                                onBack = { activeDocument = null },
                                onStateChange = { viewerState = it },
                                onFontScaleChange = { prefs.fontScale = it },
                                onThemeModeChange = {
                                    themeMode = it
                                    prefs.themeMode = it
                                },
                                appLanguage = appLanguage,
                                onLanguageChange = { language ->
                                    prefs.appLanguage = language
                                    appLanguage = language
                                },
                                onWordWrapChange = { prefs.wordWrap = it },
                                onLineNumbersChange = { prefs.showLineNumbers = it },
                                onMonoFontChange = { prefs.useMonospaceForText = it }
                            )
                        }

                        else -> {
                            HomeScreen(
                                isDark = isDark,
                                appLanguage = appLanguage,
                                onLanguageChange = { language ->
                                    prefs.appLanguage = language
                                    appLanguage = language
                                },
                                recentDocs = recentDocs,
                                onToggleTheme = {
                                    val next = if (isDark) ThemeMode.LIGHT else ThemeMode.DARK
                                    themeMode = next
                                    prefs.themeMode = next
                                },
                                onPickFile = {
                                    // Allow */* so Android file pickers never grey out .md or custom extensions.
                                    openDocumentLauncher.launch(arrayOf("*/*"))
                                },
                                onOpenRecent = { item ->
                                    openUri(item.uri, hintMimeType = null)
                                },
                                onRemoveRecent = { uriStr ->
                                    prefs.removeRecent(uriStr)
                                    recentDocs = prefs.getRecentDocuments()
                                },
                                onClearRecents = {
                                    prefs.clearRecents()
                                    recentDocs = emptyList()
                                }
                            )
                        }
                    }

                    errorDialog?.let { failure ->
                        AlertDialog(
                            onDismissRequest = { errorDialog = null },
                            containerColor = MaterialTheme.colorScheme.surface,
                            title = { Text(stringResource(failure.titleRes()), fontWeight = FontWeight.ExtraBold) },
                            text = {
                                val message = stringResource(failure.messageRes())
                                Text(message, modifier = Modifier.padding(top = 4.dp))
                            },
                            confirmButton = {
                                TextButton(onClick = { errorDialog = null }) {
                                    Text(stringResource(R.string.close), color = PvPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        )
                    }
                }
            }
        }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        intent ?: return
        when (intent.action) {
            Intent.ACTION_VIEW -> {
                val uri = intent.data ?: return
                if ((intent.flags and Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION) != 0) {
                    tryPersistReadPermission(uri)
                }
                openUri(uri, hintMimeType = intent.type)
            }
            Intent.ACTION_SEND -> {
                val streamUri = getParcelableUriExtra(intent, Intent.EXTRA_STREAM)
                if (streamUri != null) {
                    openUri(streamUri, hintMimeType = intent.type)
                    return
                }
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                if (!sharedText.isNullOrEmpty()) {
                    val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)
                    val result = DocumentLoader.loadFromInlineText(sharedText, subject, intent.type)
                    activeDocument = result.document
                    viewerState = defaultViewerState()
                }
            }
        }
    }

    private fun openUri(uri: Uri, hintMimeType: String?) {
        isLoading = true
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                DocumentLoader.loadFromUri(applicationContext, uri, hintMimeType)
            }
            isLoading = false
            when (result) {
                is LoadResult.Success -> {
                    activeDocument = result.document
                    viewerState = defaultViewerState()
                    prefs.recordRecent(result.document)
                    recentDocs = prefs.getRecentDocuments()
                }
                is LoadResult.Failure -> {
                    errorDialog = result
                }
            }
        }
    }

    private fun defaultViewerState(): ViewerState = ViewerState(
        fontScale = prefs.fontScale,
        showRaw = false,
        wordWrap = prefs.wordWrap,
        showLineNumbers = prefs.showLineNumbers,
        useMonospace = prefs.useMonospaceForText,
        jsEnabled = false
    )

    private fun tryPersistReadPermission(uri: Uri) {
        runCatching {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun getParcelableUriExtra(intent: Intent, name: String): Uri? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(name, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(name)
        }
}

private fun LoadResult.Failure.titleRes(): Int = when (reason) {
    LoadFailure.UNREADABLE -> R.string.error_unreadable_title
    LoadFailure.ACCESS_DENIED -> R.string.error_access_denied_title
    LoadFailure.OPEN_FAILED -> R.string.error_open_failed_title
}

private fun LoadResult.Failure.messageRes(): Int = when (reason) {
    LoadFailure.UNREADABLE -> R.string.error_unreadable_message
    LoadFailure.ACCESS_DENIED -> R.string.error_access_denied_message
    LoadFailure.OPEN_FAILED -> R.string.error_unknown_read
}
