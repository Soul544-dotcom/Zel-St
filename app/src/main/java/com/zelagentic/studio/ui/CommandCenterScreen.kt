package com.zelagentic.studio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zelagentic.studio.data.GitHubExporter
import com.zelagentic.studio.data.LogEntry
import com.zelagentic.studio.data.ZelLogger
import com.zelagentic.studio.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Runtime telemetry: live log stream, last execution output and the GitHub
 * deployment pipeline.
 */
@Composable
fun CommandCenterScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val logs by ZelLogger.entries.collectAsState()
    val project by viewModel.activeProject.collectAsState()
    val executionResult by viewModel.executionResult.collectAsState()
    val isExecuting by viewModel.isExecuting.collectAsState()

    var pat by remember { mutableStateOf("") }
    var repoName by remember { mutableStateOf("") }
    var exportMessage by remember { mutableStateOf<String?>(null) }
    var exporting by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    ZelBackground {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                ZelTopBar(
                    title = "Command Center",
                    subtitle = "Telemetry · deployment · diagnostics",
                    onBack = onBack,
                    actions = {
                        NeonButton(
                            text = "Clear logs",
                            onClick = { ZelLogger.clear() },
                            containerColor = ZelSurfaceHigh,
                            contentColor = ZelTextPrimary
                        )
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
                Spacer(modifier = Modifier.height(4.dp))

                GlowCard(borderColor = ZelGold) {
                    SectionTitle(text = "Active project")
                    Spacer(modifier = Modifier.height(8.dp))
                    if (project == null) {
                        Text(
                            text = "No project is open. Pick one from the project list.",
                            color = ZelTextMuted,
                            fontSize = 12.sp
                        )
                    } else {
                        val active = project
                        Text(
                            text = active?.name ?: "",
                            color = ZelTextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${active?.nodes?.size ?: 0} nodes · " +
                                "${active?.connections?.size ?: 0} links · " +
                                "status ${if (isExecuting) "running" else "idle"}",
                            color = ZelTextMuted,
                            fontSize = 11.sp
                        )
                        if (executionResult != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            ZelDivider()
                            Spacer(modifier = Modifier.height(10.dp))
                            SectionTitle(text = "Last output")
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = executionResult ?: "",
                                color = ZelTextPrimary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                GlowCard(borderColor = ZelCyan) {
                    SectionTitle(text = "Deployment")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Publish the graph as JSON plus a static HTML preview into a " +
                            "private GitHub repository.",
                        color = ZelTextMuted,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ZelTextField(
                        value = pat,
                        onValueChange = { pat = it },
                        label = "GitHub personal access token"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    ZelTextField(
                        value = repoName,
                        onValueChange = { repoName = it },
                        label = "Repository name"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeonButton(
                            text = if (exporting) "Exporting…" else "Export to GitHub",
                            onClick = {
                                val active = project
                                if (active == null) {
                                    exportMessage = "Open a project before exporting."
                                } else {
                                    exporting = true
                                    exportMessage = null
                                    scope.launch {
                                        val ok = GitHubExporter.exportProject(pat, repoName, active)
                                        exportMessage = if (ok) {
                                            "✅ Exported to GitHub"
                                        } else {
                                            "❌ Export failed — check the log stream."
                                        }
                                        exporting = false
                                    }
                                }
                            },
                            enabled = !exporting,
                            containerColor = ZelCyan,
                            modifier = Modifier.weight(1f)
                        )
                        NeonButton(
                            text = "Generate preview",
                            onClick = { viewModel.publishProject() },
                            containerColor = ZelSurfaceHigh,
                            contentColor = ZelTextPrimary
                        )
                    }
                    val message = exportMessage
                    if (message != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(text = message, color = ZelNeonGreen, fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                SectionTitle(text = "Runtime log stream (${logs.size})")
                Spacer(modifier = Modifier.height(6.dp))

                if (logs.isEmpty()) {
                    EmptyState(
                        title = "No log entries",
                        message = "Runtime events will appear here as soon as the engine runs."
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(logs.asReversed()) { entry ->
                            LogRow(entry = entry)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LogRow(entry: LogEntry) {
    var expanded by remember { mutableStateOf(false) }
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    val color = when (entry.level) {
        "ERROR" -> ZelDanger
        "WARN" -> ZelGold
        else -> ZelNeonGreen
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clickable { expanded = !expanded }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = timeFormat.format(Date(entry.timestamp)),
                color = ZelTextMuted,
                fontSize = 10.sp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${entry.tag}.${entry.method}",
                color = color,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Text(text = entry.level, color = color, fontSize = 9.sp)
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(text = entry.message, color = ZelTextPrimary, fontSize = 11.sp)
        if (expanded && entry.stackTrace.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = entry.stackTrace, color = ZelTextMuted, fontSize = 10.sp)
        }
    }
}
