import { desc, sql } from "drizzle-orm";
import Link from "next/link";
import { db } from "@/db";
import { zelProjects } from "@/db/schema";
import ZelConsole from "@/components/ZelConsole";

export const dynamic = "force-dynamic";

const FILE_TREE = `app/src/main/java/com/zelagentic/studio/
├── MainActivity.kt              Single activity + navigation state
├── data/
│   ├── ZelLogger.kt              Structured logger (400 entry ring buffer)
│   ├── Models.kt                 AgentNode · Connection · Project
│   ├── ProjectStore.kt           JSON persistence on Dispatchers.IO
│   ├── GraphEngine.kt            Execution engine + Architect Mode
│   └── GitHubExporter.kt         Repo creation + file publishing
├── viewmodel/
│   └── MainViewModel.kt          Graph state, execution, auto-build
└── ui/
    ├── Theme.kt                  ZelAlphaTheme neon dark scheme
    ├── Components.kt             ZelTopBar · GlowCard · NeonButton …
    ├── ProjectListScreen.kt      Project registry
    ├── CanvasScreen.kt           Infinite 3D canvas
    ├── AgentConfigSheet.kt       Per node configuration
    ├── CommandCenterScreen.kt    Telemetry + deployment
    └── WebViewScreen.kt          Generated preview surface`;

const FEATURES = [
  {
    title: "Infinite 3D canvas",
    body: "Pinch to zoom, drag the background to pan, drop Agents, Tools and MCP servers as glowing cards floating on a deep space grid.",
    accent: "#00E5A0",
  },
  {
    title: "Architect Mode",
    body: "Hand the Senior Agent an API key and it answers with strict JSON that becomes a wired TOOL node on the canvas.",
    accent: "#7C4DFF",
  },
  {
    title: "Execution engine",
    body: "Every tool wired into the senior agent is fetched first, the live payload is injected into the prompt, then the agent answers.",
    accent: "#FFD700",
  },
  {
    title: "Local first storage",
    body: "Projects are persisted as project.json inside app storage. No account, no cloud, no telemetry leaving the device.",
    accent: "#00BFFF",
  },
  {
    title: "Command Center",
    body: "A live ring buffer of every log event, the last agent output and a one tap GitHub Pages deployment.",
    accent: "#00E5A0",
  },
  {
    title: "Deployment",
    body: "The graph is published as JSON plus a static HTML preview into a private repository through the GitHub contents API.",
    accent: "#7C4DFF",
  },
];

const RUNTIME_FLOW = [
  { step: "01", title: "Project", body: "A named graph of nodes and wires." },
  { step: "02", title: "Nodes", body: "Senior agent, workers, tools, MCP." },
  { step: "03", title: "Tools", body: "REST calls feed live context." },
  { step: "04", title: "Agent", body: "OpenAI compatible completion." },
];

export default async function HomePage() {
  let projects: {
    id: string;
    name: string;
    nodeCount: number;
    connectionCount: number;
    updatedAt: Date;
  }[] = [];

  try {
    projects = await db
      .select({
        id: zelProjects.id,
        name: zelProjects.name,
        nodeCount: sql<number>`jsonb_array_length(${zelProjects.nodes})`,
        connectionCount: sql<number>`jsonb_array_length(${zelProjects.connections})`,
        updatedAt: zelProjects.updatedAt,
      })
      .from(zelProjects)
      .orderBy(desc(zelProjects.updatedAt))
      .limit(12);
  } catch (error) {
    console.error("Failed to load the project registry", error);
  }

  return (
    <main className="min-h-screen bg-[#0A0E1A] text-[#F2F5FF]">
      <div className="mx-auto max-w-6xl px-6 py-14">
        <header className="flex flex-wrap items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <span className="flex h-10 w-10 items-center justify-center rounded-xl border border-[#00E5A0]/40 bg-[#00E5A0]/10 text-lg font-black text-[#00E5A0]">
              Z
            </span>
            <span className="text-sm font-bold tracking-[0.24em] text-[#8A94AD] uppercase">
              Zel Agentic Studio
            </span>
          </div>
          <nav className="flex items-center gap-3 text-xs font-semibold">
            <a
              href="#architecture"
              className="rounded-lg border border-[#2C3A55] px-4 py-2 text-[#8A94AD] transition hover:border-[#00E5A0] hover:text-[#00E5A0]"
            >
              Architecture
            </a>
            <a
              href="#console"
              className="rounded-lg border border-[#2C3A55] px-4 py-2 text-[#8A94AD] transition hover:border-[#00E5A0] hover:text-[#00E5A0]"
            >
              Console
            </a>
          </nav>
        </header>

        <section className="mt-16 grid gap-10 lg:grid-cols-[minmax(0,1.35fr)_minmax(0,1fr)] lg:items-center">
          <div>
            <span className="inline-flex items-center gap-2 rounded-full border border-[#00E5A0]/30 bg-[#00E5A0]/10 px-4 py-1.5 text-[11px] font-bold uppercase tracking-[0.18em] text-[#00E5A0]">
              Native Android · Kotlin · Jetpack Compose
            </span>
            <h1 className="mt-6 text-[clamp(2.5rem,6vw,4.25rem)] font-black leading-[0.98] tracking-tight">
              Build AI agents
              <span className="block bg-gradient-to-r from-[#00E5A0] via-[#7C4DFF] to-[#FFD700] bg-clip-text text-transparent">
                on a 3D canvas
              </span>
            </h1>
            <p className="mt-6 max-w-xl text-base leading-relaxed text-[#8A94AD]">
              Zel Agentic Studio is a node based builder for AI agents. Drag
              Agents, Tools and MCP servers onto an infinite canvas, wire them
              together and let the Senior Agent orchestrate the run. Hand it an
              API key and Architect Mode creates the tool node for you.
            </p>
            <div className="mt-8 flex flex-wrap gap-3">
              <a
                href="#architecture"
                className="rounded-xl bg-[#00E5A0] px-6 py-3 text-sm font-bold text-black transition hover:bg-[#33f0b4]"
              >
                Explore the codebase
              </a>
              <a
                href="#console"
                className="rounded-xl border border-[#2C3A55] px-6 py-3 text-sm font-semibold text-[#F2F5FF] transition hover:border-[#7C4DFF] hover:text-[#7C4DFF]"
              >
                Open the console
              </a>
            </div>
            <dl className="mt-12 grid max-w-xl grid-cols-2 gap-4 sm:grid-cols-4">
              {[
                ["14", "Kotlin files"],
                ["2.8k", "lines of code"],
                ["6", "modules"],
                ["1", "APK"],
              ].map(([value, label]) => (
                <div
                  key={label}
                  className="rounded-xl border border-[#1B2436] bg-[#121826] px-4 py-3"
                >
                  <dt className="text-2xl font-black text-[#00E5A0]">{value}</dt>
                  <dd className="mt-1 text-[11px] uppercase tracking-[0.14em] text-[#8A94AD]">
                    {label}
                  </dd>
                </div>
              ))}
            </dl>
          </div>

          <div className="rounded-3xl border border-[#1B2436] bg-[#121826] p-6">
            <div className="flex items-center justify-between">
              <h2 className="text-xs font-bold uppercase tracking-[0.18em] text-[#8A94AD]">
                Runtime flow
              </h2>
              <span className="rounded-full bg-[#7C4DFF]/15 px-3 py-1 text-[10px] font-bold uppercase tracking-[0.14em] text-[#7C4DFF]">
                GraphEngine
              </span>
            </div>
            <ol className="mt-5 space-y-3">
              {RUNTIME_FLOW.map((item, index) => (
                <li
                  key={item.step}
                  className="flex items-start gap-4 rounded-2xl border border-[#1B2436] bg-[#0A0E1A] px-4 py-3"
                >
                  <span className="mt-0.5 font-mono text-xs font-bold text-[#00E5A0]">
                    {item.step}
                  </span>
                  <span>
                    <span className="block text-sm font-bold">{item.title}</span>
                    <span className="mt-1 block text-xs text-[#8A94AD]">
                      {item.body}
                    </span>
                  </span>
                  {index < RUNTIME_FLOW.length - 1 ? (
                    <span className="ml-auto self-center text-[#2C3A55]">
                      ↓
                    </span>
                  ) : null}
                </li>
              ))}
            </ol>
          </div>
        </section>

        <section className="mt-24">
          <h2 className="text-xs font-bold uppercase tracking-[0.22em] text-[#8A94AD]">
            Capabilities
          </h2>
          <div className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {FEATURES.map((feature) => (
              <article
                key={feature.title}
                className="rounded-2xl border border-[#1B2436] bg-[#121826] p-5"
                style={{ borderTopColor: feature.accent, borderTopWidth: 3 }}
              >
                <h3 className="text-base font-bold">{feature.title}</h3>
                <p className="mt-2 text-sm leading-relaxed text-[#8A94AD]">
                  {feature.body}
                </p>
              </article>
            ))}
          </div>
        </section>

        <section id="architecture" className="mt-24 scroll-mt-10">
          <h2 className="text-xs font-bold uppercase tracking-[0.22em] text-[#8A94AD]">
            Project layout
          </h2>
          <div className="mt-6 grid gap-6 lg:grid-cols-[minmax(0,1fr)_minmax(0,1fr)]">
            <pre className="overflow-x-auto rounded-2xl border border-[#1B2436] bg-[#0A0E1A] p-6 font-mono text-[12px] leading-relaxed text-[#8A94AD]">
              {FILE_TREE}
            </pre>
            <div className="rounded-2xl border border-[#1B2436] bg-[#121826] p-6">
              <h3 className="text-sm font-bold">Build stack</h3>
              <ul className="mt-4 space-y-3 text-sm text-[#8A94AD]">
                {[
                  ["JDK", "17"],
                  ["Gradle", "8.7"],
                  ["Android Gradle Plugin", "8.4.0"],
                  ["Kotlin", "1.9.24"],
                  ["Compose compiler", "1.5.14"],
                  ["Compose BOM", "2024.02.00"],
                  ["Networking", "OkHttp 4.12.0"],
                  ["Serialization", "Gson 2.10.1"],
                  ["Application id", "com.zelagentic.studio"],
                ].map(([label, value]) => (
                  <li
                    key={label}
                    className="flex items-center justify-between border-b border-[#1B2436] pb-2"
                  >
                    <span>{label}</span>
                    <span className="font-mono text-xs text-[#00E5A0]">
                      {value}
                    </span>
                  </li>
                ))}
              </ul>
              <p className="mt-5 text-xs leading-relaxed text-[#8A94AD]">
                The CI workflow at <code>.github/workflows/build-apk.yml</code>{" "}
                provisions JDK 17, the Android SDK and Gradle 8.7, then uploads
                the debug APK as a build artifact.
              </p>
            </div>
          </div>
        </section>

        <section id="console" className="mt-24 scroll-mt-10">
          <h2 className="text-xs font-bold uppercase tracking-[0.22em] text-[#8A94AD]">
            Project console
          </h2>
          <p className="mt-3 max-w-2xl text-sm leading-relaxed text-[#8A94AD]">
            Publish a manifest exported from the mobile studio. It is stored in
            PostgreSQL and rendered with the same neon canvas language used by
            the Android client.
          </p>
          <div className="mt-6">
            <ZelConsole />
          </div>
        </section>

        <section className="mt-24">
          <div className="flex flex-wrap items-end justify-between gap-4">
            <h2 className="text-xs font-bold uppercase tracking-[0.22em] text-[#8A94AD]">
              Published projects
            </h2>
            <span className="text-xs text-[#8A94AD]">
              {projects.length} in the registry
            </span>
          </div>

          {projects.length === 0 ? (
            <p className="mt-6 rounded-2xl border border-dashed border-[#2C3A55] px-6 py-10 text-center text-sm text-[#8A94AD]">
              Nothing published yet — push the sample manifest from the console
              above.
            </p>
          ) : (
            <div className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
              {projects.map((project) => (
                <Link
                  key={project.id}
                  href={`/projects/${project.id}`}
                  className="group rounded-2xl border border-[#1B2436] bg-[#121826] p-5 transition hover:border-[#00E5A0]"
                >
                  <h3 className="text-base font-bold transition group-hover:text-[#00E5A0]">
                    {project.name}
                  </h3>
                  <p className="mt-2 font-mono text-[11px] text-[#8A94AD]">
                    {project.id}
                  </p>
                  <div className="mt-4 flex gap-2 text-[11px] font-bold">
                    <span className="rounded-lg bg-[#00E5A0]/12 px-3 py-1.5 text-[#00E5A0]">
                      {project.nodeCount} nodes
                    </span>
                    <span className="rounded-lg bg-[#7C4DFF]/12 px-3 py-1.5 text-[#7C4DFF]">
                      {project.connectionCount} links
                    </span>
                  </div>
                </Link>
              ))}
            </div>
          )}
        </section>

        <footer className="mt-24 border-t border-[#1B2436] pt-8 text-xs text-[#8A94AD]">
          Zel Agentic Studio — native Android client plus this companion
          console. Built with Kotlin, Jetpack Compose, OkHttp and Drizzle.
        </footer>
      </div>
    </main>
  );
}
