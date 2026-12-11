package com.zelagentic.studio.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zelagentic.studio.data.AgentNode
import com.zelagentic.studio.viewmodel.MainViewModel
import java.util.UUID

/**
 * The infinite 3D canvas: nodes float on a dark grid, wires are drawn as
 * glowing bezier curves and Architect Mode can spawn new tool nodes for you.
 */
@Composable
fun CanvasScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenCommandCenter: () -> Unit = {}
) {
    val project by viewModel.activeProject.collectAsState()
    val selectedNode by viewModel.selectedNode.collectAsState()
    val nodeStatuses by viewModel.nodeStatuses.collectAsState()
    val isExecuting by viewModel.isExecuting.collectAsState()
    val executionResult by viewModel.executionResult.collectAsState()

    // Auto-Build state
    var showSetupDialog by remember { mutableStateOf(false) }
    val setupPrompt by viewModel.setupPrompt.collectAsState()
    val setupMsg by viewModel.setupResultMessage.collectAsState()

    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var showAddMenu by remember { mutableStateOf(false) }
    var pendingLinkSourceId by remember { mutableStateOf<String?>(null) }

    val currentProject = project

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ZelBackground)
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(0.5f, 2.5f)
                    offset += pan
                }
            }
    ) {
        // ---------------------------------------------------------------
        // Grid + wires
        // ---------------------------------------------------------------
        Canvas(modifier = Modifier.fillMaxSize()) {
            val gridSize = 48.dp.toPx() * scale
            if (gridSize > 1f) {
                var gx = offset.x % gridSize
                while (gx < size.width) {
                    drawLine(
                        color = Color(0x142A3A5C),
                        start = Offset(gx, 0f),
                        end = Offset(gx, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                    gx += gridSize
                }
                var gy = offset.y % gridSize
                while (gy < size.height) {
                    drawLine(
                        color = Color(0x142A3A5C),
                        start = Offset(0f, gy),
                        end = Offset(size.width, gy),
                        strokeWidth = 1.dp.toPx()
                    )
                    gy += gridSize
                }
            }

            val graph = currentProject
            if (graph != null) {
                graph.connections.forEach { conn ->
                    val from = graph.nodes.find { it.id == conn.fromNodeId }
                    val to = graph.nodes.find { it.id == conn.toNodeId }
                    if (from != null && to != null) {
                        val start = Offset(from.x * scale + offset.x + 140f, from.y * scale + offset.y + 40f)
                        val end = Offset(to.x * scale + offset.x, to.y * scale + offset.y + 40f)
                        val path = Path().apply {
                            moveTo(start.x, start.y)
                            val cpOffset = (start.x - end.x) / 2
                            cubicTo(start.x - cpOffset, start.y, end.x + cpOffset, end.y, end.x, end.y)
                        }
                        drawPath(path, Color(0xFF00E5A0), style = Stroke(width = 4.dp.toPx()))
                    }
                }
            }
        }

        // ---------------------------------------------------------------
        // Nodes
        // ---------------------------------------------------------------
        currentProject?.nodes?.forEach { node ->
            val status = nodeStatuses[node.id] ?: "IDLE"
            val isSelected = selectedNode?.id == node.id
            NodeCard(
                node = node,
                status = status,
                isSelected = isSelected,
                scale = scale,
                modifier = Modifier.offset {
                    IntOffset(
                        (node.x * scale + offset.x).toInt(),
                        (node.y * scale + offset.y).toInt()
                    )
                },
                onMove = { dx, dy -> viewModel.updateNodePosition(node.id, dx, dy) },
                onSelect = {
                    val pending = pendingLinkSourceId
                    if (pending != null && pending != node.id) {
                        viewModel.connectNodes(pending, node.id)
                        pendingLinkSourceId = null
                    } else {
                        viewModel.selectedNode.value = node
                    }
                },
                onStartLink = { pendingLinkSourceId = node.id },
                onDelete = { viewModel.deleteNode(node.id) }
            )
        }

        // ---------------------------------------------------------------
        // Top bar
        // ---------------------------------------------------------------
        ZelTopBar(
            title = currentProject?.name ?: "Canvas",
            subtitle = "Pinch to zoom · drag the background to pan",
            onBack = onBack,
            actions = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NeonButton(
                        text = "Auto-Build",
                        onClick = { showSetupDialog = true },
                        containerColor = ZelViolet,
                        contentColor = Color.White
                    )
                    NeonButton(
                        text = if (isExecuting) "Running…" else "Run Graph",
                        onClick = { viewModel.executeGraph("Execute Project") },
                        enabled = !isExecuting
                    )
                    IconButton(onClick = onOpenCommandCenter) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Command Center",
                            tint = ZelNeonGreen
                        )
                    }
                }
            }
        )

        // ---------------------------------------------------------------
        // Connection hint
        // ---------------------------------------------------------------
        if (pendingLinkSourceId != null) {
            Card(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 92.dp),
                colors = CardDefaults.cardColors(containerColor = ZelSurfaceHigh),
                border = BorderStroke(1.dp, ZelNeonGreen),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Select a target node to create the wire",
                        color = ZelTextPrimary,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    IconButton(onClick = { pendingLinkSourceId = null }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cancel link",
                            tint = ZelTextMuted
                        )
                    }
                }
            }
        }

        // ---------------------------------------------------------------
        // Execution output
        // ---------------------------------------------------------------
        val result = executionResult
        if (result != null) {
            Card(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
                    .fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = ZelSurface),
                border = BorderStroke(1.dp, ZelOutline),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SectionTitle(text = "Execution output", modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.clearExecutionResult() }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss output",
                                tint = ZelTextMuted
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = result, color = ZelTextPrimary, fontSize = 12.sp)
                }
            }
        }

        // ---------------------------------------------------------------
        // Add node FAB
        // ---------------------------------------------------------------
        FloatingActionButton(
            onClick = { showAddMenu = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp),
            containerColor = ZelNeonGreen
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add Node",
                tint = Color.Black
            )
        }
    }

    // -------------------------------------------------------------------
    // Add node menu
    // -------------------------------------------------------------------
    if (showAddMenu) {
        val existingCount = currentProject?.nodes?.size ?: 0
        val baseX = 80f + (existingCount % 4) * 190f
        val baseY = 120f + (existingCount % 4) * 140f
        AlertDialog(
            onDismissRequest = { showAddMenu = false },
            title = { Text(text = "Add Node", color = ZelTextPrimary) },
            text = {
                Column {
                    NeonButton(
                        text = "Senior Agent",
                        onClick = {
                            viewModel.addNode(
                                AgentNode(
                                    id = UUID.randomUUID().toString(),
                                    title = "Senior Agent",
                                    nodeType = "AGENT",
                                    x = baseX,
                                    y = baseY,
                                    isSenior = true
                                )
                            )
                            showAddMenu = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    NeonButton(
                        text = "Worker Agent",
                        onClick = {
                            viewModel.addNode(
                                AgentNode(
                                    id = UUID.randomUUID().toString(),
                                    title = "Worker Agent",
                                    nodeType = "AGENT",
                                    x = baseX,
                                    y = baseY + 120f
                                )
                            )
                            showAddMenu = false
                        },
                        containerColor = ZelSurfaceHigh,
                        contentColor = ZelTextPrimary,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    NeonButton(
                        text = "REST API Tool",
                        onClick = {
                            viewModel.addNode(
                                AgentNode(
                                    id = UUID.randomUUID().toString(),
                                    title = "API Tool",
                                    nodeType = "TOOL",
                                    x = baseX + 200f,
                                    y = baseY
                                )
                            )
                            showAddMenu = false
                        },
                        containerColor = ZelViolet,
                        contentColor = Color.White,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    NeonButton(
                        text = "MCP Server",
                        onClick = {
                            viewModel.addNode(
                                AgentNode(
                                    id = UUID.randomUUID().toString(),
                                    title = "MCP Server",
                                    nodeType = "MCP",
                                    x = baseX + 200f,
                                    y = baseY + 120f
                                )
                            )
                            showAddMenu = false
                        },
                        containerColor = ZelCyan,
                        contentColor = Color.Black,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                GhostButton(text = "Close", onClick = { showAddMenu = false })
            }
        )
    }

    // -------------------------------------------------------------------
    // Auto-Build dialog
    // -------------------------------------------------------------------
    if (showSetupDialog) {
        AlertDialog(
            onDismissRequest = { showSetupDialog = false },
            title = { Text(text = "Auto-Build with AI", color = ZelTextPrimary) },
            text = {
                Column {
                    Text(
                        text = "Tell the Senior Agent what to build. " +
                            "(e.g. 'Here is my Twelve Data key: xxx. Set it up.')",
                        color = ZelTextMuted,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = setupPrompt,
                        onValueChange = { viewModel.setupPrompt.value = it },
                        placeholder = { Text(text = "Enter prompt or API key...") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )
                    val message = setupMsg
                    if (message != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(text = message, color = ZelNeonGreen, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                NeonButton(
                    text = "Build",
                    onClick = { viewModel.autoBuildWithAI() },
                    enabled = !isExecuting
                )
            },
            dismissButton = {
                GhostButton(text = "Close", onClick = { showSetupDialog = false })
            }
        )
    }

    // -------------------------------------------------------------------
    // Node configuration sheet
    // -------------------------------------------------------------------
    selectedNode?.let { node ->
        AgentConfigSheet(
            node = node,
            onDismiss = { viewModel.selectedNode.value = null },
            onSave = { viewModel.saveNodeConfig(it) },
            onDelete = { viewModel.deleteNode(node.id) }
        )
    }
}

/** A single floating node of the canvas. */
@Composable
private fun NodeCard(
    node: AgentNode,
    status: String,
    isSelected: Boolean,
    scale: Float,
    modifier: Modifier = Modifier,
    onMove: (Float, Float) -> Unit,
    onSelect: () -> Unit,
    onStartLink: () -> Unit,
    onDelete: () -> Unit
) {
    val borderColor = when {
        node.isSenior -> Color(0xFFFFD700)
        node.nodeType == "TOOL" -> Color(0xFF7C4DFF)
        node.nodeType == "MCP" -> Color(0xFF00BFFF)
        else -> Color(0xFF00E5A0)
    }

    Column(
        modifier = modifier
            .graphicsLayer {
                translationZ = if (isSelected) 26f else 10f
                shadowElevation = if (isSelected) 20f else 8f
            }
            .pointerInput(node.id) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val safeScale = if (scale <= 0f) 1f else scale
                    onMove(dragAmount.x / safeScale, dragAmount.y / safeScale)
                }
            }
            .clickable { onSelect() }
    ) {
        Card(
            modifier = Modifier
                .width(140.dp)
                .height(80.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF121826)),
            border = BorderStroke(2.dp, borderColor),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = node.title,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = node.nodeType, color = borderColor, fontSize = 10.sp)
                if (status != "IDLE") {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(text = status, color = Color.Yellow, fontSize = 9.sp)
                }
            }
        }

        Row(
            modifier = Modifier.padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(borderColor)
                    .clickable { onStartLink() }
            )
            if (isSelected) {
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete node",
                        tint = ZelDanger
                    )
                }
            }
        }
    }
}
