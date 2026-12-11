import { desc, sql } from "drizzle-orm";
import { db } from "@/db";
import { zelProjects, type ZelConnection, type ZelProject } from "@/db/schema";

export const dynamic = "force-dynamic";

type ProjectPayload = {
  id?: string;
  name?: string;
  nodes?: unknown;
  connections?: unknown;
  indexHtml?: string;
};

function asConnections(value: unknown): ZelConnection[] {
  if (!Array.isArray(value)) return [];
  return value.filter(
    (entry): entry is ZelConnection =>
      typeof entry === "object" &&
      entry !== null &&
      typeof (entry as ZelConnection).fromNodeId === "string" &&
      typeof (entry as ZelConnection).toNodeId === "string",
  );
}

/**
 * Lists every project that was published from the Android studio.
 */
export async function GET() {
  try {
    const rows = await db
      .select({
        id: zelProjects.id,
        name: zelProjects.name,
        nodeCount: sql<number>`jsonb_array_length(${zelProjects.nodes})`,
        connectionCount: sql<number>`jsonb_array_length(${zelProjects.connections})`,
        source: zelProjects.source,
        updatedAt: zelProjects.updatedAt,
      })
      .from(zelProjects)
      .orderBy(desc(zelProjects.updatedAt));

    return Response.json({ ok: true, projects: rows });
  } catch (error) {
    return Response.json(
      {
        ok: false,
        error:
          error instanceof Error ? error.message : "Failed to list projects",
      },
      { status: 500 },
    );
  }
}

/**
 * Ingests a project manifest. The payload matches the `project.json` file
 * that the Android app writes to disk and pushes to GitHub.
 */
export async function POST(request: Request) {
  try {
    const payload = (await request.json()) as ProjectPayload;
    const name = (payload.name ?? "").trim();

    if (!name) {
      return Response.json(
        { ok: false, error: "A project name is required" },
        { status: 400 },
      );
    }

    const id =
      typeof payload.id === "string" && payload.id.trim()
        ? payload.id.trim()
        : `zel-${Date.now().toString(36)}`;

    const nodes = Array.isArray(payload.nodes) ? payload.nodes : [];
    const connections = asConnections(payload.connections);
    const indexHtml =
      typeof payload.indexHtml === "string" ? payload.indexHtml : "";

    await db
      .insert(zelProjects)
      .values({
        id,
        name,
        nodes,
        connections,
        indexHtml,
        source: "android",
        updatedAt: new Date(),
      })
      .onConflictDoUpdate({
        target: zelProjects.id,
        set: {
          name,
          nodes,
          connections,
          indexHtml,
          updatedAt: new Date(),
        },
      });

    const manifest: ZelProject = {
      id,
      name,
      nodes: nodes as ZelProject["nodes"],
      connections,
      indexHtml,
    };

    return Response.json({ ok: true, project: manifest });
  } catch (error) {
    return Response.json(
      {
        ok: false,
        error:
          error instanceof Error ? error.message : "Failed to store project",
      },
      { status: 500 },
    );
  }
}
