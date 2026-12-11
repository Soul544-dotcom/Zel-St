import {
  jsonb,
  pgTable,
  text,
  timestamp,
} from "drizzle-orm/pg-core";

/**
 * A node of the Zel canvas. The shape is byte-for-byte compatible with the
 * Kotlin `AgentNode` data class so an exported `project.json` can be replayed
 * in the web console.
 */
export type ZelAgentNode = {
  id: string;
  title: string;
  nodeType: "AGENT" | "TOOL" | "MCP";
  x: number;
  y: number;
  baseUrl: string;
  apiKey: string;
  model: string;
  systemPrompt: string;
  isSenior: boolean;
  toolUrl: string;
  toolMethod: string;
  toolHeadersJson: string;
  mcpServerUrl: string;
};

/** Directed wire between two nodes. */
export type ZelConnection = {
  fromNodeId: string;
  toNodeId: string;
};

/** Full project manifest as persisted by the Android app. */
export type ZelProject = {
  id: string;
  name: string;
  nodes: ZelAgentNode[];
  connections: ZelConnection[];
  indexHtml: string;
};

export const zelProjects = pgTable("zel_projects", {
  id: text("id").primaryKey(),
  name: text("name").notNull(),
  nodes: jsonb("nodes").notNull().default([]),
  connections: jsonb("connections").notNull().default([]),
  indexHtml: text("index_html").notNull().default(""),
  source: text("source").notNull().default("android"),
  createdAt: timestamp("created_at", { withTimezone: true })
    .notNull()
    .defaultNow(),
  updatedAt: timestamp("updated_at", { withTimezone: true })
    .notNull()
    .defaultNow(),
});

export type ZelProjectRow = typeof zelProjects.$inferSelect;
