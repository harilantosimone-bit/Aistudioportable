package com.example.ui.screens

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.model.ConsoleEntry
import com.example.data.model.ConsoleLevel
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldTerminal
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceBorder
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioVoid

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebPreviewPane(
    htmlCode: String,
    reloadKey: Int,
    consoleLogs: List<ConsoleEntry>,
    isOnline: Boolean,
    onConsoleLog: (ConsoleLevel, String, Int) -> Unit,
    onClearConsole: () -> Unit,
    onReload: () -> Unit,
    onFixErrorWithAi: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showConsole by remember { mutableStateOf(false) }
    var useMobileFrame by remember { mutableStateOf(false) }
    var lastLoadedSignature by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    val errorCount = remember(consoleLogs) {
        consoleLogs.count { it.level == ConsoleLevel.ERROR }
    }
    val latestError = remember(consoleLogs) {
        consoleLogs.lastOrNull { it.level == ConsoleLevel.ERROR }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Preview Toolbar
        Surface(
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioSurfaceBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(
                        onClick = onReload,
                        modifier = Modifier.testTag("reload_preview_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_reload_preview),
                            tint = ElectricCyan,
                        )
                    }
                    IconButton(
                        onClick = { useMobileFrame = !useMobileFrame },
                        modifier = Modifier.testTag("toggle_frame_button"),
                    ) {
                        Icon(
                            imageVector = if (useMobileFrame) Icons.Rounded.Fullscreen else Icons.Rounded.PhoneAndroid,
                            contentDescription = "Basculer cadre mobile",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (latestError != null && isOnline) {
                        Button(
                            onClick = {
                                onFixErrorWithAi(
                                    "Corrige cette erreur JavaScript dans l'application (ligne ${latestError.lineNumber}) : ${latestError.message}"
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CoralError.copy(alpha = 0.2f),
                                contentColor = CoralError,
                            ),
                            shape = CircleShape,
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("auto_fix_js_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoFixHigh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Corriger IA",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }

                    Surface(
                        onClick = { showConsole = !showConsole },
                        color = if (errorCount > 0) CoralError.copy(alpha = 0.16f) else StudioSurfaceElevated,
                        shape = CircleShape,
                        border = BorderStroke(
                            1.dp,
                            if (errorCount > 0) CoralError.copy(alpha = 0.45f) else StudioSurfaceBorder
                        ),
                        modifier = Modifier.testTag("toggle_console_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Terminal,
                                contentDescription = "Afficher la console JS",
                                tint = if (errorCount > 0) CoralError else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (errorCount > 0) "Console ($errorCount)" else "Console (${consoleLogs.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (errorCount > 0) CoralError else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        // Sandboxed Live WebView
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(StudioBackground)
                .padding(if (useMobileFrame) 16.dp else 0.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = if (useMobileFrame) MaterialTheme.shapes.extraLarge else MaterialTheme.shapes.extraSmall,
                border = if (useMobileFrame) BorderStroke(2.dp, StudioSurfaceBorder) else null,
                modifier = if (useMobileFrame) {
                    Modifier
                        .width(360.dp)
                        .fillMaxSize()
                } else {
                    Modifier.fillMaxSize()
                },
            ) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                allowFileAccess = false
                                allowContentAccess = false
                                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                useWideViewPort = true
                                loadWithOverviewMode = true
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                ): Boolean {
                                    val url = request?.url?.toString().orEmpty()
                                    return !url.startsWith("https://vibe-preview.local")
                                }
                            }
                            webChromeClient = object : WebChromeClient() {
                                override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                                    consoleMessage?.let { msg ->
                                        val level = when (msg.messageLevel()) {
                                            ConsoleMessage.MessageLevel.ERROR -> ConsoleLevel.ERROR
                                            ConsoleMessage.MessageLevel.WARNING -> ConsoleLevel.WARN
                                            else -> ConsoleLevel.LOG
                                        }
                                        onConsoleLog(
                                            level,
                                            msg.message().orEmpty(),
                                            msg.lineNumber(),
                                        )
                                    }
                                    return true
                                }
                            }
                        }
                    },
                    update = { webView ->
                        val signature = htmlCode.hashCode() to reloadKey
                        if (lastLoadedSignature != signature) {
                            lastLoadedSignature = signature
                            webView.loadDataWithBaseURL(
                                "https://vibe-preview.local/",
                                htmlCode,
                                "text/html",
                                "UTF-8",
                                null,
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(if (useMobileFrame) MaterialTheme.shapes.extraLarge else MaterialTheme.shapes.extraSmall),
                )
            }
        }

        // Collapsible Console Drawer
        AnimatedVisibility(visible = showConsole) {
            Surface(
                color = StudioVoid,
                border = BorderStroke(1.dp, StudioSurfaceBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(StudioSurface)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Sortie Console JS",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldTerminal,
                        )
                        IconButton(onClick = onClearConsole) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = "Vider la console",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    if (consoleLogs.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Aucun message console pour le moment.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(consoleLogs, key = { it.id }) { entry ->
                                val color = when (entry.level) {
                                    ConsoleLevel.ERROR -> CoralError
                                    ConsoleLevel.WARN -> AmberWarning
                                    ConsoleLevel.LOG -> EmeraldTerminal
                                }
                                Text(
                                    text = "[L${entry.lineNumber}] ${entry.message}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = color,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
