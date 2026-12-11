import { eq } from "drizzle-orm";
import { db } from "@/db";
import { zelProjects } from "@/db/schema";

export const dynamic = "force-dynamic";

type RouteContext = { params: Promise<{ id: string }> };

export async function GET(_request: Request, context: RouteContext) {
  try {
    const { id } = await context.params;
    const rows = await db
      .select()
      .from(zelProjects)
      .where(eq(zelProjects.id, id))
      .limit(1);

    if (rows.length === 0) {
      return Response.json(
        { ok: false, error: "Project not found" },
        { status: 404 },
      );
    }

    const row = rows[0];
    return Response.json({
      ok: true,
      project: {
        id: row.id,
        name: row.name,
        nodes: row.nodes,
        connections: row.connections,
        indexHtml: row.indexHtml,
        updatedAt: row.updatedAt,
      },
    });
  } catch (error) {
    return Response.json(
      {
        ok: false,
        error:
          error instanceof Error ? error.message : "Failed to load project",
      },
      { status: 500 },
    );
  }
}

export async function DELETE(_request: Request, context: RouteContext) {
  try {
    const { id } = await context.params;
    await db.delete(zelProjects).where(eq(zelProjects.id, id));
    return Response.json({ ok: true, id });
  } catch (error) {
    return Response.json(
      {
        ok: false,
        error:
          error instanceof Error ? error.message : "Failed to delete project",
      },
      { status: 500 },
    );
  }
}
