package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOut
import com.example.data.network.NetworkMonitor
import com.example.data.repository.VibeAiRepository
import com.example.data.repository.VibeProjectRepository
import com.example.firebase.configureAppCheck
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.StudioWorkspaceScreen
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.VibeStudioTheme
import com.example.ui.viewmodel.VibeStudioViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Step 1: Configure App Check with launch intent before any UI or Firebase operations.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        setContent {
            VibeStudioTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = StudioBackground,
                ) {
                    VibeStudioApp()
                }
            }
        }
    }
}

@Composable
private fun VibeStudioApp() {
    val context = LocalContext.current
    val networkMonitor = remember(context) { NetworkMonitor(context) }
    DisposableEffect(networkMonitor) {
        onDispose { networkMonitor.unregister() }
    }
    val isOnline by networkMonitor.isOnline.collectAsStateWithLifecycle()

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            isOnline = isOnline,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
        )
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedStudioShell(
                currentUserId = uid,
                userEmail = user.email,
                isOnline = isOnline,
            )
        }
    }
}

@Composable
private fun AuthenticatedStudioShell(
    currentUserId: String,
    userEmail: String?,
    isOnline: Boolean,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: VibeStudioViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                VibeStudioViewModel(
                    projectRepository = VibeProjectRepository(db),
                    aiRepository = VibeAiRepository(),
                    currentUserId = currentUserId,
                )
            }
        }
    )

    val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
    val selectedProjectId by viewModel.selectedProjectId.collectAsStateWithLifecycle()
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val activeMessages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val generationState by viewModel.generationState.collectAsStateWithLifecycle()
    val consoleLogs by viewModel.consoleLogs.collectAsStateWithLifecycle()
    val previewReloadKey by viewModel.previewReloadKey.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()

    if (selectedProjectId == null) {
        ProjectsScreen(
            userEmail = userEmail,
            isOnline = isOnline,
            projectsState = projectsState,
            bannerMessage = bannerMessage,
            onDismissBanner = viewModel::dismissBanner,
            onCreateFromPrompt = { prompt, title ->
                viewModel.createAndGenerateFromPrompt(prompt, title, isOnline)
            },
            onCreateBlank = viewModel::createBlankProject,
            onOpenProject = viewModel::openProject,
            onDeleteProject = viewModel::deleteProject,
            onSignOut = {
                signOut(credentialManager = credentialManager, scope = scope)
            },
        )
    } else {
        val project = activeProject
        if (project == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = ElectricCyan)
            }
        } else {
            StudioWorkspaceScreen(
                project = project,
                messages = activeMessages,
                generationState = generationState,
                consoleLogs = consoleLogs,
                previewReloadKey = previewReloadKey,
                isOnline = isOnline,
                bannerMessage = bannerMessage,
                onDismissBanner = viewModel::dismissBanner,
                onDismissGenerationError = viewModel::dismissGenerationError,
                onBack = viewModel::closeProject,
                onSendPrompt = { prompt -> viewModel.sendVibePrompt(prompt, isOnline) },
                onSaveCode = viewModel::saveManualHtmlEdit,
                onRenameProject = viewModel::renameActiveProject,
                onConsoleLog = viewModel::addConsoleLog,
                onClearConsole = viewModel::clearConsole,
                onReloadPreview = viewModel::reloadPreview,
            )
        }
    }
}
