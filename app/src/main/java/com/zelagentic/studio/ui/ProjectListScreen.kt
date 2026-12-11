package com.zelagentic.studio.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zelagentic.studio.data.Project
import com.zelagentic.studio.viewmodel.MainViewModel

/**
 * Landing screen: every saved project plus the entry points for the command
 * center and the generated HTML preview.
 */
@Composable
fun ProjectListScreen(
    viewModel: MainViewModel,
    onOpenCommandCenter: () -> Unit = {},
    onOpenPreview: (Project) -> Unit = {}
) {
    val projects by viewModel.projects.collectAsState()
    var showCreateDialog by remember { mutableStateOf(false) }
    var projectName by remember { mutableStateOf("") }

    ZelBackground {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                ZelTopBar(
                    title = "Zel Agentic Studio",
                    subtitle = "${projects.size} project(s) · 3D agent builder",
                    actions = {
                        IconButton(onClick = onOpenCommandCenter) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Command Center",
                                tint = ZelNeonGreen
                            )
                        }
                    }
                )
            },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = { showCreateDialog = true },
                    containerColor = ZelNeonGreen,
                    contentColor = Color.Black,
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "New project"
                        )
                    },
                    text = {
                        Text(text = "New Project", fontWeight = FontWeight.Bold)
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                if (projects.isEmpty()) {
                    EmptyState(
                        title = "No projects yet",
                        message = "Create a project, drop Agents, Tools and MCP servers on the canvas " +
                            "and let the Senior Agent orchestrate them."
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(projects, key = { it.id }) { project ->
                            ProjectCard(
                                project = project,
                                onOpen = { viewModel.openProject(project) },
                                onPreview = { onOpenPreview(project) },
                                onDelete = { viewModel.deleteProject(project.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(text = "New Project", color = ZelTextPrimary) },
            text = {
                Column {
                    ZelTextField(
                        value = projectName,
                        onValueChange = { projectName = it },
                        label = "Project name"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "The Senior Agent is added from the canvas in the next step.",
                        color = ZelTextMuted,
                        fontSize = 11.sp
                    )
                }
            },
            confirmButton = {
                NeonButton(
                    text = "Create",
                    onClick = {
                        val trimmed = projectName.trim()
                        if (trimmed.isNotEmpty()) {
                            viewModel.createProject(trimmed)
                            projectName = ""
                            showCreateDialog = false
                        }
                    }
                )
            },
            dismissButton = {
                GhostButton(text = "Cancel", onClick = { showCreateDialog = false })
            }
        )
    }
}

@Composable
private fun ProjectCard(
    project: Project,
    onOpen: () -> Unit,
    onPreview: () -> Unit,
    onDelete: () -> Unit
) {
    GlowCard(borderColor = ZelViolet) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.name,
                    color = ZelTextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${project.nodes.size} nodes · ${project.connections.size} links",
                    color = ZelTextMuted,
                    fontSize = 11.sp
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete project",
                    tint = ZelDanger
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        ZelDivider()
        Spacer(modifier = Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeonButton(
                text = "Open Canvas",
                onClick = onOpen,
                modifier = Modifier.weight(1f)
            )
            NeonButton(
                text = "Preview",
                onClick = onPreview,
                containerColor = ZelCyan,
                contentColor = Color.Black
            )
        }
    }
}
