package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.StarterVibeCatalog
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
import com.example.ui.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectsScreen(
    userEmail: String?,
    isOnline: Boolean,
    projectsState: UiState<List<VibeProject>>,
    bannerMessage: String?,
    onDismissBanner: () -> Unit,
    onCreateFromPrompt: (prompt: String, title: String) -> Unit,
    onCreateBlank: () -> Unit,
    onOpenProject: (String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onSignOut: () -> Unit,
) {
    var promptText by remember { mutableStateOf("") }
    var projectPendingDelete by remember { mutableStateOf<VibeProject?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(bannerMessage) {
        if (!bannerMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(bannerMessage)
            onDismissBanner()
        }
    }

    Scaffold(
        containerColor = StudioBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = StudioBackground,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.vibe_studio_icon),
                            contentDescription = stringResource(R.string.cd_studio_logo),
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp)),
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                            )
                            if (!userEmail.isNullOrBlank()) {
                                Text(
                                    text = userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                },
                actions = {
                    Surface(
                        color = if (isOnline) EmeraldTerminal.copy(alpha = 0.14f) else CoralError.copy(alpha = 0.14f),
                        shape = CircleShape,
                        border = BorderStroke(
                            1.dp,
                            if (isOnline) EmeraldTerminal.copy(alpha = 0.35f) else CoralError.copy(alpha = 0.35f)
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = if (isOnline) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                                contentDescription = null,
                                tint = if (isOnline) EmeraldTerminal else CoralError,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(if (isOnline) R.string.status_online else R.string.status_offline),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isOnline) EmeraldTerminal else CoralError,
                            )
                        }
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = stringResource(R.string.cd_sign_out),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (!isOnline) {
                    item {
                        Surface(
                            color = CoralError.copy(alpha = 0.12f),
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, CoralError.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WifiOff,
                                    contentDescription = null,
                                    tint = CoralError,
                                )
                                Text(
                                    text = stringResource(R.string.internet_required_banner),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoralError,
                                )
                            }
                        }
                    }
                }

                // New Vibe Composer Card
                item {
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = StudioSurface,
                        border = BorderStroke(1.dp, StudioSurfaceBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            ElectricCyan.copy(alpha = 0.08f),
                                            IndigoAccent.copy(alpha = 0.06f),
                                            Color.Transparent,
                                        )
                                    )
                                )
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = stringResource(R.string.new_vibe_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }

                            OutlinedTextField(
                                value = promptText,
                                onValueChange = { promptText = it },
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.new_vibe_hint),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                },
                                minLines = 2,
                                maxLines = 4,
                                shape = MaterialTheme.shapes.medium,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ElectricCyan,
                                    unfocusedBorderColor = StudioSurfaceBorder,
                                    focusedContainerColor = StudioVoid.copy(alpha = 0.65f),
                                    unfocusedContainerColor = StudioVoid.copy(alpha = 0.55f),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("new_vibe_prompt_input"),
                            )

                            // Starter Vibe Chips
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                StarterVibeCatalog.quickIdeas.forEach { idea ->
                                    Surface(
                                        onClick = {
                                            if (isOnline) {
                                                onCreateFromPrompt(idea.prompt, idea.title)
                                            } else {
                                                promptText = idea.prompt
                                            }
                                        },
                                        shape = CircleShape,
                                        color = StudioSurfaceElevated,
                                        border = BorderStroke(1.dp, StudioSurfaceBorder),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = idea.title,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = ElectricCyan,
                                            )
                                            Text(
                                                text = "• ${idea.tag}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedButton(
                                    onClick = onCreateBlank,
                                    enabled = isOnline,
                                    shape = MaterialTheme.shapes.medium,
                                    border = BorderStroke(1.dp, StudioSurfaceBorder),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("create_blank_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = "Vierge")
                                }

                                Button(
                                    onClick = {
                                        val clean = promptText.trim()
                                        if (clean.isNotEmpty()) {
                                            promptText = ""
                                            onCreateFromPrompt(clean, clean.take(36))
                                        }
                                    },
                                    enabled = promptText.isNotBlank() && isOnline,
                                    shape = MaterialTheme.shapes.medium,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricCyan,
                                        contentColor = StudioVoid,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("create_vibe_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Créer avec l'IA",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                            }
                        }
                    }
                }

                // Section Title
                item {
                    Text(
                        text = stringResource(R.string.recent_projects_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }

                when (projectsState) {
                    UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = ElectricCyan)
                            }
                        }
                    }

                    is UiState.Error -> {
                        item {
                            Surface(
                                color = CoralError.copy(alpha = 0.12f),
                                shape = MaterialTheme.shapes.large,
                                border = BorderStroke(1.dp, CoralError.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = projectsState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CoralError,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                    }

                    is UiState.Success -> {
                        val projects = projectsState.data
                        if (projects.isEmpty()) {
                            item {
                                Surface(
                                    color = StudioSurface.copy(alpha = 0.65f),
                                    shape = MaterialTheme.shapes.large,
                                    border = BorderStroke(1.dp, StudioSurfaceBorder),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(28.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Code,
                                            contentDescription = null,
                                            tint = ElectricCyan,
                                            modifier = Modifier.size(36.dp),
                                        )
                                        Text(
                                            text = stringResource(R.string.empty_projects_title),
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Text(
                                            text = stringResource(R.string.empty_projects_subtitle),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        } else {
                            items(projects, key = { it.id }) { project ->
                                ProjectItemCard(
                                    project = project,
                                    onClick = { onOpenProject(project.id) },
                                    onDeleteClick = { projectPendingDelete = project },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    projectPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { projectPendingDelete = null },
            containerColor = StudioSurfaceElevated,
            title = { Text("Supprimer le projet ?") },
            text = {
                Text("« ${target.title} » et tout son historique IA seront supprimés définitivement.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteProject(target.id)
                        projectPendingDelete = null
                    }
                ) {
                    Text("Supprimer", color = CoralError)
                }
            },
            dismissButton = {
                TextButton(onClick = { projectPendingDelete = null }) {
                    Text("Annuler")
                }
            },
        )
    }
}

@Composable
private fun ProjectItemCard(
    project: VibeProject,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val dateFormatter = remember { SimpleDateFormat("dd MMM • HH:mm", Locale.FRENCH) }
    val updatedText = project.updatedAt?.toDate()?.let { dateFormatter.format(it) } ?: "Synchronisé"

    Surface(
        shape = MaterialTheme.shapes.large,
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioSurfaceBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .testTag("project_card_${project.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = project.title.ifBlank { "Sans titre" },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Surface(
                        color = IndigoAccent.copy(alpha = 0.16f),
                        shape = CircleShape,
                    ) {
                        Text(
                            text = project.framework.ifBlank { "HTML5" },
                            style = MaterialTheme.typography.labelSmall,
                            color = IndigoAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }

                if (project.description.isNotBlank() || project.lastPrompt.isNotBlank()) {
                    Text(
                        text = project.description.ifBlank { project.lastPrompt },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Text(
                    text = "$updatedText • ${project.messageCount} msg",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                )
            }

            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier.testTag("delete_project_${project.id}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_project),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = ElectricCyan,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(22.dp),
            )
        }
    }
}
