package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ConsoleEntry
import com.example.data.model.ConsoleLevel
import com.example.data.model.VibeMessage
import com.example.data.model.VibeProject
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldTerminal
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceBorder
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioVoid
import com.example.ui.viewmodel.GenerationUiState

private enum class StudioTab {
    VIBE,
    PREVIEW,
    CODE,
}

private val QUICK_REFINEMENTS = listOf(
    "Ajoute des animations fluides",
    "Rends le design encore plus néon",
    "Ajoute des effets sonores WebAudio",
    "Optimise pour mobile tactile",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioWorkspaceScreen(
    project: VibeProject,
    messages: List<VibeMessage>,
    generationState: GenerationUiState,
    consoleLogs: List<ConsoleEntry>,
    previewReloadKey: Int,
    isOnline: Boolean,
    bannerMessage: String?,
    onDismissBanner: () -> Unit,
    onDismissGenerationError: () -> Unit,
    onBack: () -> Unit,
    onSendPrompt: (String) -> Unit,
    onSaveCode: (String) -> Unit,
    onRenameProject: (String) -> Unit,
    onConsoleLog: (ConsoleLevel, String, Int) -> Unit,
    onClearConsole: () -> Unit,
    onReloadPreview: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var activeTab by rememberSaveable { mutableStateOf(StudioTab.VIBE) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameDraft by remember(project.title) { mutableStateOf(project.title) }
    val snackbarHostState = remember { SnackbarHostState() }
    var localCopiedNotice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(bannerMessage) {
        if (!bannerMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(bannerMessage)
            onDismissBanner()
        }
    }

    LaunchedEffect(localCopiedNotice) {
        if (!localCopiedNotice.isNullOrBlank()) {
            snackbarHostState.showSnackbar(localCopiedNotice!!)
            localCopiedNotice = null
        }
    }

    val errorCount = remember(consoleLogs) {
        consoleLogs.count { it.level == ConsoleLevel.ERROR }
    }

    Scaffold(
        containerColor = StudioBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = StudioSurface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("studio_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.small)
                            .clickable {
                                renameDraft = project.title
                                showRenameDialog = true
                            }
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(
                                text = project.title.ifBlank { "Sans titre" },
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = project.framework,
                                style = MaterialTheme.typography.labelSmall,
                                color = IndigoAccent,
                                maxLines = 1,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Renommer",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                },
                actions = {
                    Icon(
                        imageVector = if (isOnline) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                        contentDescription = stringResource(if (isOnline) R.string.status_online else R.string.status_offline),
                        tint = if (isOnline) EmeraldTerminal else CoralError,
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .size(18.dp),
                    )
                    IconButton(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "${project.title} (Vibe Studio HTML)")
                                putExtra(Intent.EXTRA_TEXT, project.htmlCode)
                            }
                            context.startActivity(
                                Intent.createChooser(shareIntent, "Exporter le code HTML")
                            )
                        },
                        modifier = Modifier.testTag("export_html_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = stringResource(R.string.cd_export_html),
                            tint = ElectricCyan,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
        ) {
            val isWideScreen = maxWidth >= 720.dp

            if (isWideScreen) {
                // Tablet / Foldable Split Studio
                Row(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) {
                        StudioModeBar(
                            tabs = listOf(StudioTab.VIBE, StudioTab.CODE),
                            activeTab = if (activeTab == StudioTab.PREVIEW) StudioTab.VIBE else activeTab,
                            errorCount = errorCount,
                            onSelectTab = { activeTab = it },
                        )
                        if (activeTab == StudioTab.CODE) {
                            CodeEditorPane(
                                savedHtmlCode = project.htmlCode,
                                onApplyCode = onSaveCode,
                                onCopiedToast = { localCopiedNotice = "Code copié dans le presse-papiers." },
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            VibeChatPane(
                                messages = messages,
                                generationState = generationState,
                                isOnline = isOnline,
                                hasCode = project.htmlCode.isNotBlank(),
                                onSendPrompt = onSendPrompt,
                                onDismissError = onDismissGenerationError,
                                onOpenPreview = { activeTab = StudioTab.PREVIEW },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(StudioSurfaceBorder)
                    )

                    WebPreviewPane(
                        htmlCode = project.htmlCode,
                        reloadKey = previewReloadKey,
                        consoleLogs = consoleLogs,
                        isOnline = isOnline,
                        onConsoleLog = onConsoleLog,
                        onClearConsole = onClearConsole,
                        onReload = onReloadPreview,
                        onFixErrorWithAi = { fixPrompt ->
                            onSendPrompt(fixPrompt)
                        },
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight(),
                    )
                }
            } else {
                // Compact Mobile Studio with 3-Tab Switcher
                Column(modifier = Modifier.fillMaxSize()) {
                    StudioModeBar(
                        tabs = listOf(StudioTab.VIBE, StudioTab.PREVIEW, StudioTab.CODE),
                        activeTab = activeTab,
                        errorCount = errorCount,
                        onSelectTab = { activeTab = it },
                    )

                    Box(modifier = Modifier.weight(1f)) {
                        when (activeTab) {
                            StudioTab.VIBE -> VibeChatPane(
                                messages = messages,
                                generationState = generationState,
                                isOnline = isOnline,
                                hasCode = project.htmlCode.isNotBlank(),
                                onSendPrompt = onSendPrompt,
                                onDismissError = onDismissGenerationError,
                                onOpenPreview = { activeTab = StudioTab.PREVIEW },
                            )

                            StudioTab.PREVIEW -> WebPreviewPane(
                                htmlCode = project.htmlCode,
                                reloadKey = previewReloadKey,
                                consoleLogs = consoleLogs,
                                isOnline = isOnline,
                                onConsoleLog = onConsoleLog,
                                onClearConsole = onClearConsole,
                                onReload = onReloadPreview,
                                onFixErrorWithAi = { fixPrompt ->
                                    activeTab = StudioTab.VIBE
                                    onSendPrompt(fixPrompt)
                                },
                            )

                            StudioTab.CODE -> CodeEditorPane(
                                savedHtmlCode = project.htmlCode,
                                onApplyCode = { updated ->
                                    onSaveCode(updated)
                                    activeTab = StudioTab.PREVIEW
                                },
                                onCopiedToast = { localCopiedNotice = "Code copié dans le presse-papiers." },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = StudioSurfaceElevated,
            title = { Text("Renommer le projet") },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    singleLine = true,
                    label = { Text("Nom du projet") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameProject(renameDraft)
                        showRenameDialog = false
                    },
                    enabled = renameDraft.isNotBlank(),
                ) {
                    Text("Enregistrer", color = ElectricCyan)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Annuler")
                }
            },
        )
    }
}

@Composable
private fun StudioModeBar(
    tabs: List<StudioTab>,
    activeTab: StudioTab,
    errorCount: Int,
    onSelectTab: (StudioTab) -> Unit,
) {
    Surface(
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioSurfaceBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            tabs.forEach { tab ->
                val isSelected = tab == activeTab
                val label = when (tab) {
                    StudioTab.VIBE -> stringResource(R.string.tab_vibe)
                    StudioTab.PREVIEW -> if (errorCount > 0) "Aperçu ($errorCount)" else stringResource(R.string.tab_preview)
                    StudioTab.CODE -> stringResource(R.string.tab_code)
                }
                val icon: ImageVector = when (tab) {
                    StudioTab.VIBE -> Icons.Rounded.AutoAwesome
                    StudioTab.PREVIEW -> Icons.Rounded.PlayArrow
                    StudioTab.CODE -> Icons.Rounded.Code
                }
                val activeTint = when {
                    tab == StudioTab.PREVIEW && errorCount > 0 -> CoralError
                    tab == StudioTab.PREVIEW -> EmeraldTerminal
                    else -> ElectricCyan
                }

                Surface(
                    onClick = { onSelectTab(tab) },
                    shape = MaterialTheme.shapes.medium,
                    color = if (isSelected) activeTint.copy(alpha = 0.16f) else Color.Transparent,
                    border = if (isSelected) BorderStroke(1.dp, activeTint.copy(alpha = 0.45f)) else null,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("studio_tab_${tab.name.lowercase()}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isSelected) activeTint else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) activeTint else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VibeChatPane(
    messages: List<VibeMessage>,
    generationState: GenerationUiState,
    isOnline: Boolean,
    hasCode: Boolean,
    onSendPrompt: (String) -> Unit,
    onDismissError: () -> Unit,
    onOpenPreview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var inputPrompt by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val isStreaming = generationState is GenerationUiState.Streaming

    LaunchedEffect(messages.size, generationState) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (messages.isEmpty() && !isStreaming) {
                item {
                    Surface(
                        color = StudioSurface,
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, StudioSurfaceBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Prêt à coder",
                                style = MaterialTheme.typography.titleMedium,
                                color = ElectricCyan,
                            )
                            Text(
                                text = "Décrivez ce que vous voulez ajouter, modifier ou styliser. Chaque itération met automatiquement à jour l'aperçu interactif.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                val isUser = msg.role == VibeMessage.ROLE_USER
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                ) {
                    Surface(
                        color = if (isUser) ElectricCyan.copy(alpha = 0.16f) else StudioSurfaceElevated,
                        shape = RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (isUser) 16.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 16.dp,
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isUser) ElectricCyan.copy(alpha = 0.4f) else StudioSurfaceBorder
                        ),
                        modifier = Modifier.fillMaxWidth(0.88f),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = msg.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (!isUser && msg.codeApplied) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = EmeraldTerminal,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "Code appliqué",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldTerminal,
                                        )
                                    }

                                    if (hasCode) {
                                        Surface(
                                            onClick = onOpenPreview,
                                            color = EmeraldTerminal.copy(alpha = 0.16f),
                                            shape = CircleShape,
                                            modifier = Modifier.heightIn(min = 36.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PlayArrow,
                                                    contentDescription = null,
                                                    tint = EmeraldTerminal,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                                Text(
                                                    text = "Tester",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = EmeraldTerminal,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (generationState is GenerationUiState.Streaming) {
                item {
                    Surface(
                        color = StudioSurface,
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = generationState.statusLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ElectricCyan,
                                )
                            }
                            LinearProgressIndicator(
                                color = ElectricCyan,
                                trackColor = StudioSurfaceElevated,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = generationState is GenerationUiState.Error) {
            val errMsg = (generationState as? GenerationUiState.Error)?.message.orEmpty()
            Surface(
                color = CoralError.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, CoralError.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                shape = MaterialTheme.shapes.medium,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = CoralError,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = errMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = CoralError,
                        )
                    }
                    TextButton(onClick = onDismissError) {
                        Text("OK", color = CoralError)
                    }
                }
            }
        }

        // Quick Refinements Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QUICK_REFINEMENTS.forEach { chip ->
                Surface(
                    onClick = {
                        if (isOnline && !isStreaming) {
                            onSendPrompt(chip)
                        } else {
                            inputPrompt = chip
                        }
                    },
                    shape = CircleShape,
                    color = StudioSurfaceElevated,
                    border = BorderStroke(1.dp, StudioSurfaceBorder),
                ) {
                    Text(
                        text = chip,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }
        }

        // Docked Prompt Bar
        Surface(
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioSurfaceBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = inputPrompt,
                    onValueChange = { inputPrompt = it },
                    enabled = !isStreaming,
                    placeholder = {
                        Text(
                            text = if (isOnline) "Demandez une modification à l'IA…" else "Connexion Internet requise…",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    maxLines = 4,
                    shape = MaterialTheme.shapes.large,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = StudioSurfaceBorder,
                        focusedContainerColor = StudioVoid,
                        unfocusedContainerColor = StudioVoid,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("studio_prompt_input"),
                )

                Surface(
                    onClick = {
                        val clean = inputPrompt.trim()
                        if (clean.isNotEmpty() && !isStreaming && isOnline) {
                            inputPrompt = ""
                            onSendPrompt(clean)
                        }
                    },
                    enabled = inputPrompt.isNotBlank() && !isStreaming && isOnline,
                    shape = CircleShape,
                    color = if (inputPrompt.isNotBlank() && !isStreaming && isOnline) ElectricCyan else StudioSurfaceElevated,
                    modifier = Modifier
                        .size(50.dp)
                        .testTag("studio_send_prompt_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.cd_send_prompt),
                            tint = if (inputPrompt.isNotBlank() && !isStreaming && isOnline) StudioVoid else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}
