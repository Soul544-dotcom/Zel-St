package com.zelagentic.studio.data

/**
 * A single node on the Zel canvas.
 *
 * [nodeType] is one of "AGENT", "TOOL" or "MCP". Agent nodes talk to an
 * OpenAI-compatible chat completion endpoint, tool nodes describe a REST
 * endpoint that is fetched before the agent reasons, and MCP nodes describe
 * an MCP server URL.
 */
data class AgentNode(
    val id: String,
    val title: String,
    val nodeType: String,
    val x: Float,
    val y: Float,

    val baseUrl: String = "https://api.groq.com/openai/v1",
    val apiKey: String = "",
    val model: String = "llama-3.3-70b-versatile",
    val systemPrompt: String = "You are a helpful AI assistant.",
    val isSenior: Boolean = false,

    val toolUrl: String = "",
    val toolMethod: String = "GET",
    val toolHeadersJson: String = "{\"Authorization\": \"Bearer YOUR_KEY\"}",

    val mcpServerUrl: String = ""
)

/** Directed wire between two nodes: [fromNodeId] feeds [toNodeId]. */
data class Connection(
    val fromNodeId: String,
    val toNodeId: String
)

/** A persisted graph project. */
data class Project(
    val id: String,
    val name: String,
    val nodes: List<AgentNode>,
    val connections: List<Connection>,
    val indexHtml: String = ""
)

/** Payload returned by the Architect agent when it auto-builds a node. */
data class AutoBuildResponse(
    val action: String,
    val title: String? = null,
    val toolUrl: String? = null,
    val toolMethod: String? = null,
    val toolHeaders: String? = null,
    val question: String? = null
)
