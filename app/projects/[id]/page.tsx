import { eq } from "drizzle-orm";
import Link from "next/link";
import { notFound } from "next/navigation";
import GraphCanvas from "@/components/GraphCanvas";
import { db } from "@/db";
import { zelProjects, type ZelAgentNode, type ZelConnection } from "@/db/schema";

export const dynamic = "force-dynamic";

type PageContext = { params: Promise<{ id: string }> };

function nodeColor(node: ZelAgentNode): string {
  if (node.isSenior) return "#FFD700";
  if (node.nodeType === "TOOL") return "#7C4DFF";
  if (node.nodeType === "MCP") return "#00BFFF";
  return "#00E5A0";
}

export default async function ProjectPage({ params }: PageContext) {
  const { id } = await params;

  const rows = await db
    .select()
    .from(zelProjects)
    .where(eq(zelProjects.id, id))
    .limit(1);

  if (rows.length === 0) {
    notFound();
  }

  const project = rows[0];
  const nodes = (project.nodes ?? []) as ZelAgentNode[];
  const connections = (project.connections ?? []) as ZelConnection[];

  return (
    <main className="min-h-screen bg-[#0A0E1A] text-[#F2F5FF]">
      <div className="mx-auto max-w-6xl px-6 py-12">
        <Link
          href="/"
          className="inline-flex items-center gap-2 text-xs font-bold uppercase tracking-[0.18em] text-[#8A94AD] transition hover:text-[#00E5A0]"
        >
          ‹ Console
        </Link>

        <header className="mt-6 flex flex-wrap items-end justify-between gap-6">
          <div>
            <h1 className="text-[clamp(2rem,5vw,3rem)] font-black leading-tight">
              {project.name}
            </h1>
            <p className="mt-2 font-mono text-xs text-[#8A94AD]">{project.id}</p>
          </div>
          <div className="flex gap-3 text-xs font-bold">
            <span className="rounded-lg bg-[#00E5A0]/12 px-4 py-2 text-[#00E5A0]">
              {nodes.length} nodes
            </span>
            <span className="rounded-lg bg-[#7C4DFF]/12 px-4 py-2 text-[#7C4DFF]">
              {connections.length} links
            </span>
          </div>
        </header>

        <section className="mt-10">
          <GraphCanvas nodes={nodes} connections={connections} />
        </section>

        <section className="mt-12 grid gap-6 lg:grid-cols-[minmax(0,1.4fr)_minmax(0,1fr)]">
          <div className="rounded-2xl border border-[#1B2436] bg-[#121826] p-6">
            <h2 className="text-xs font-bold uppercase tracking-[0.18em] text-[#8A94AD]">
              Nodes
            </h2>
            {nodes.length === 0 ? (
              <p className="mt-4 text-sm text-[#8A94AD]">No nodes.</p>
            ) : (
              <div className="mt-4 overflow-x-auto">
                <table className="w-full text-left text-xs">
                  <thead>
                    <tr className="text-[#8A94AD]">
                      <th className="pb-3 font-semibold">Title</th>
                      <th className="pb-3 font-semibold">Type</th>
                      <th className="pb-3 font-semibold">Model</th>
                      <th className="pb-3 font-semibold">Endpoint</th>
                    </tr>
                  </thead>
                  <tbody>
                    {nodes.map((node) => (
                      <tr
                        key={node.id}
                        className="border-t border-[#1B2436] align-top"
                      >
                        <td className="py-3 pr-4 font-semibold">
                          {node.title}
                        </td>
                        <td className="py-3 pr-4">
                          <span
                            className="rounded-md px-2 py-1 font-bold"
                            style={{
                              color: nodeColor(node),
                              backgroundColor: `${nodeColor(node)}1f`,
                            }}
                          >
                            {node.nodeType}
                            {node.isSenior ? " · senior" : ""}
                          </span>
                        </td>
                        <td className="py-3 pr-4 font-mono text-[#8A94AD]">
                          {node.model || "—"}
                        </td>
                        <td className="py-3 font-mono text-[#8A94AD]">
                          {node.toolUrl || node.mcpServerUrl || node.baseUrl || "—"}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}

            <h2 className="mt-10 text-xs font-bold uppercase tracking-[0.18em] text-[#8A94AD]">
              Connections
            </h2>
            {connections.length === 0 ? (
              <p className="mt-4 text-sm text-[#8A94AD]">No wires.</p>
            ) : (
              <ul className="mt-4 space-y-2">
                {connections.map((connection) => {
                  const from = nodes.find(
                    (node) => node.id === connection.fromNodeId,
                  );
                  const to = nodes.find(
                    (node) => node.id === connection.toNodeId,
                  );
                  return (
                    <li
                      key={`${connection.fromNodeId}-${connection.toNodeId}`}
                      className="flex items-center gap-3 rounded-xl border border-[#1B2436] bg-[#0A0E1A] px-4 py-2.5 text-xs"
                    >
                      <span className="font-semibold">{from?.title ?? "?"}</span>
                      <span className="text-[#00E5A0]">──▶</span>
                      <span className="font-semibold">{to?.title ?? "?"}</span>
                    </li>
                  );
                })}
              </ul>
            )}
          </div>

          <div className="rounded-2xl border border-[#1B2436] bg-[#121826] p-6">
            <h2 className="text-xs font-bold uppercase tracking-[0.18em] text-[#8A94AD]">
              Generated preview
            </h2>
            {project.indexHtml ? (
              <iframe
                title={`${project.name} preview`}
                srcDoc={project.indexHtml}
                sandbox="allow-same-origin"
                className="mt-4 h-[420px] w-full rounded-xl border border-[#1B2436] bg-[#0A0E1A]"
              />
            ) : (
              <p className="mt-4 text-sm leading-relaxed text-[#8A94AD]">
                This project has no generated page yet. Open it on the device
                and press <span className="text-[#00E5A0]">Generate preview</span>{" "}
                in the Command Center to publish the static HTML version.
              </p>
            )}
          </div>
        </section>
      </div>
    </main>
  );
}
