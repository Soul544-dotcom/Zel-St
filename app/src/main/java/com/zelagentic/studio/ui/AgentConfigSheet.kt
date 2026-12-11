package com.zelagentic.studio.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zelagentic.studio.data.AgentNode

/**
 * Configuration sheet for a single canvas node. Agents expose their model
 * credentials, tools expose their REST contract and MCP nodes expose their
 * server URL.
 */
@Composable
fun AgentConfigSheet(
    node: AgentNode,
    onDismiss: () -> Unit,
    onSave: (AgentNode) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var title by remember { mutableStateOf(node.title) }
    var baseUrl by remember { mutableStateOf(node.baseUrl) }
    var apiKey by remember { mutableStateOf(node.apiKey) }
    var model by remember { mutableStateOf(node.model) }
    var systemPrompt by remember { mutableStateOf(node.systemPrompt) }
    var isSenior by remember { mutableStateOf(node.isSenior) }
    var toolUrl by remember { mutableStateOf(node.toolUrl) }
    var toolMethod by remember { mutableStateOf(node.toolMethod) }
    var toolHeaders by remember { mutableStateOf(node.toolHeadersJson) }
    var mcpUrl by remember { mutableStateOf(node.mcpServerUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Configure ${node.nodeType}", color = ZelTextPrimary) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(text = "Node Title") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                when (node.nodeType) {
                    "AGENT" -> {
                        OutlinedTextField(
                            value = baseUrl,
                            onValueChange = { baseUrl = it },
                            label = { Text(text = "Base URL") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = apiKey,
                            onValueChange = { apiKey = it },
                            label = { Text(text = "API Key") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = model,
                            onValueChange = { model = it },
                            label = { Text(text = "Model Name") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = systemPrompt,
                            onValueChange = { systemPrompt = it },
                            label = { Text(text = "System Prompt") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = isSenior, onCheckedChange = { isSenior = it })
                            Text(text = "Make Senior Agent", color = ZelTextPrimary)
                        }
                    }
                    "TOOL" -> {
                        OutlinedTextField(
                            value = toolUrl,
                            onValueChange = { toolUrl = it },
                            label = { Text(text = "API Endpoint URL") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = toolMethod,
                            onValueChange = { toolMethod = it },
                            label = { Text(text = "Method (GET/POST)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = toolHeaders,
                            onValueChange = { toolHeaders = it },
                            label = { Text(text = "Headers (JSON)") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3
                        )
                    }
                    "MCP" -> {
                        OutlinedTextField(
                            value = mcpUrl,
                            onValueChange = { mcpUrl = it },
                            label = { Text(text = "MCP Server URL (SSE)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    else -> {
                        Text(
                            text = "Unknown node type '${node.nodeType}'.",
                            color = ZelTextMuted
                        )
                    }
                }
            }
        },
        confirmButton = {
            NeonButton(
                text = "Save",
                onClick = {
                    onSave(
                        node.copy(
                            title = title,
                            baseUrl = baseUrl,
                            apiKey = apiKey,
                            model = model,
                            systemPrompt = systemPrompt,
                            isSenior = isSenior,
                            toolUrl = toolUrl,
                            toolMethod = toolMethod,
                            toolHeadersJson = toolHeaders,
                            mcpServerUrl = mcpUrl
                        )
                    )
                }
            )
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text(text = "Delete", color = ZelDanger)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(text = "Cancel", color = ZelTextMuted)
                }
            }
        }
    )
}
