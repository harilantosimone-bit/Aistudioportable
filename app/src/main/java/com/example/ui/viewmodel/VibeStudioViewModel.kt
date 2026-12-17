package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ConsoleEntry
import com.example.data.model.ConsoleLevel
import com.example.data.model.StarterVibeCatalog
import com.example.data.model.VibeMessage
import com.example.data.model.VibeProject
import com.example.data.repository.VibeAiRepository
import com.example.data.repository.VibeProjectRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface GenerationUiState {
    data object Idle : GenerationUiState
    data class Streaming(val charCount: Int, val statusLabel: String) : GenerationUiState
    data class Error(val message: String) : GenerationUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class VibeStudioViewModel(
    private val projectRepository: VibeProjectRepository,
    private val aiRepository: VibeAiRepository,
    private val currentUserId: String,
) : ViewModel() {

    val projectsState: StateFlow<UiState<List<VibeProject>>> =
        projectRepository.observeProjects(currentUserId)
            .map<List<VibeProject>, UiState<List<VibeProject>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing projects", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Impossible de charger vos projets."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    private val _selectedProjectId = MutableStateFlow<String?>(null)
    val selectedProjectId: StateFlow<String?> = _selectedProjectId.asStateFlow()

    val activeProject: StateFlow<VibeProject?> = combine(
        projectsState,
        _selectedProjectId,
    ) { state, selectedId ->
        if (selectedId == null) {
            null
        } else {
            (state as? UiState.Success)?.data?.firstOrNull { it.id == selectedId }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = null,
    )

    val activeMessages: StateFlow<List<VibeMessage>> = _selectedProjectId
        .flatMapLatest { projectId ->
            if (projectId.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                projectRepository.observeMessages(currentUserId, projectId)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing project messages", firestoreError ?: error)
                        emit(emptyList())
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList(),
        )

    private val _generationState = MutableStateFlow<GenerationUiState>(GenerationUiState.Idle)
    val generationState: StateFlow<GenerationUiState> = _generationState.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _consoleLogs = MutableStateFlow<List<ConsoleEntry>>(emptyList())
    val consoleLogs: StateFlow<List<ConsoleEntry>> = _consoleLogs.asStateFlow()

    private val _previewReloadKey = MutableStateFlow(0)
    val previewReloadKey: StateFlow<Int> = _previewReloadKey.asStateFlow()

    private var consoleIdSeq = 0L

    fun openProject(projectId: String) {
        _selectedProjectId.value = projectId
        _consoleLogs.value = emptyList()
        _generationState.value = GenerationUiState.Idle
        _previewReloadKey.value += 1
    }

    fun closeProject() {
        _selectedProjectId.value = null
        _consoleLogs.value = emptyList()
        _generationState.value = GenerationUiState.Idle
    }

    fun createBlankProject() {
        viewModelScope.launch {
            val result = projectRepository.createProject(
                userId = currentUserId,
                title = "Nouveau Prototype",
                description = "Espace HTML5 prêt pour le vibe coding.",
                framework = "HTML5 + CSS + JS",
                htmlCode = StarterVibeCatalog.defaultStarterHtml,
                lastPrompt = "",
            )
            result.onSuccess { newId ->
                openProject(newId)
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Échec de la création du projet."
            }
        }
    }

    fun createAndGenerateFromPrompt(
        prompt: String,
        suggestedTitle: String = "Nouveau Vibe",
        isOnline: Boolean,
    ) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty()) return
        if (!isOnline) {
            _bannerMessage.value = "Connexion Internet requise pour générer avec l'IA."
            return
        }

        viewModelScope.launch {
            _generationState.value = GenerationUiState.Streaming(0, "Création de l'espace cloud…")
            val createResult = projectRepository.createProject(
                userId = currentUserId,
                title = suggestedTitle.take(80),
                description = trimmed.take(140),
                framework = "HTML5 + CSS + JS",
                htmlCode = StarterVibeCatalog.defaultStarterHtml,
                lastPrompt = trimmed,
            )

            createResult.onSuccess { projectId ->
                openProject(projectId)
                runAiIteration(
                    projectId = projectId,
                    userPrompt = trimmed,
                    currentHtml = "",
                    history = emptyList(),
                    currentMessageCount = 0L,
                    isOnline = true,
                )
            }.onFailure { err ->
                _generationState.value = GenerationUiState.Error(
                    err.localizedMessage ?: "Impossible de créer le projet sur Firestore."
                )
            }
        }
    }

    fun sendVibePrompt(prompt: String, isOnline: Boolean) {
        val project = activeProject.value ?: return
        val trimmed = prompt.trim()
        if (trimmed.isEmpty()) return
        if (!isOnline) {
            _generationState.value = GenerationUiState.Error(
                "Connexion Internet requise. Reconnectez-vous pour continuer."
            )
            return
        }
        if (_generationState.value is GenerationUiState.Streaming) return

        viewModelScope.launch {
            runAiIteration(
                projectId = project.id,
                userPrompt = trimmed,
                currentHtml = project.htmlCode,
                history = activeMessages.value,
                currentMessageCount = project.messageCount,
                isOnline = true,
            )
        }
    }

    private suspend fun runAiIteration(
        projectId: String,
        userPrompt: String,
        currentHtml: String,
        history: List<VibeMessage>,
        currentMessageCount: Long,
        isOnline: Boolean,
    ) {
        if (!isOnline) {
            _generationState.value = GenerationUiState.Error("Connexion Internet requise.")
            return
        }

        _generationState.value = GenerationUiState.Streaming(0, "L'assistant IA réfléchit…")
        projectRepository.addMessage(
            userId = currentUserId,
            projectId = projectId,
            role = VibeMessage.ROLE_USER,
            content = userPrompt,
            codeApplied = false,
        )

        try {
            val generated = aiRepository.generateOrIterateApp(
                userPrompt = userPrompt,
                currentHtmlCode = currentHtml,
                recentMessages = history,
                onStreamingChars = { count ->
                    _generationState.value = GenerationUiState.Streaming(
                        charCount = count,
                        statusLabel = "Écriture du code en direct ($count car.)…",
                    )
                },
            )

            val updateResult = projectRepository.updateProjectAfterAi(
                userId = currentUserId,
                projectId = projectId,
                title = generated.title,
                description = generated.description,
                framework = generated.framework,
                htmlCode = generated.htmlCode,
                lastPrompt = userPrompt,
                messageCount = currentMessageCount + 2L,
            )

            updateResult.onFailure { err ->
                Log.e(TAG, "Failed saving AI project update", err)
            }

            projectRepository.addMessage(
                userId = currentUserId,
                projectId = projectId,
                role = VibeMessage.ROLE_ASSISTANT,
                content = generated.summary,
                codeApplied = true,
            )

            _consoleLogs.value = emptyList()
            _previewReloadKey.value += 1
            _generationState.value = GenerationUiState.Idle
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI generation failed", e)
            val msg = e.localizedMessage ?: "Erreur lors de la génération IA."
            _generationState.value = GenerationUiState.Error(msg)
            projectRepository.addMessage(
                userId = currentUserId,
                projectId = projectId,
                role = VibeMessage.ROLE_ASSISTANT,
                content = "Erreur IA : $msg",
                codeApplied = false,
            )
        }
    }

    fun saveManualHtmlEdit(newHtml: String) {
        val project = activeProject.value ?: return
        viewModelScope.launch {
            val result = projectRepository.updateProjectHtml(
                userId = currentUserId,
                projectId = project.id,
                htmlCode = newHtml,
            )
            result.onSuccess {
                _consoleLogs.value = emptyList()
                _previewReloadKey.value += 1
                _bannerMessage.value = "Code enregistré et aperçu mis à jour."
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Échec de l'enregistrement du code."
            }
        }
    }

    fun renameActiveProject(newTitle: String) {
        val project = activeProject.value ?: return
        viewModelScope.launch {
            val result = projectRepository.renameProject(currentUserId, project.id, newTitle)
            result.onSuccess {
                _bannerMessage.value = "Projet renommé."
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Impossible de renommer le projet."
            }
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            val result = projectRepository.deleteProject(currentUserId, projectId)
            result.onSuccess {
                if (_selectedProjectId.value == projectId) {
                    closeProject()
                }
                _bannerMessage.value = "Projet supprimé."
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Impossible de supprimer le projet."
            }
        }
    }

    fun addConsoleLog(level: ConsoleLevel, message: String, lineNumber: Int) {
        val nextId = ++consoleIdSeq
        val updated = (_consoleLogs.value + ConsoleEntry(nextId, level, message, lineNumber)).takeLast(60)
        _consoleLogs.value = updated
    }

    fun clearConsole() {
        _consoleLogs.value = emptyList()
    }

    fun reloadPreview() {
        _consoleLogs.value = emptyList()
        _previewReloadKey.value += 1
    }

    fun dismissGenerationError() {
        if (_generationState.value is GenerationUiState.Error) {
            _generationState.value = GenerationUiState.Idle
        }
    }

    fun dismissBanner() {
        _bannerMessage.value = null
    }

    private companion object {
        const val TAG = "VibeStudioVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
