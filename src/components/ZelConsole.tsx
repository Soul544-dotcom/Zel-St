"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";

const SAMPLE = JSON.stringify(
  {
    id: "demo-senior-pipeline",
    name: "Twelve Data Price Agent",
    nodes: [
      {
        id: "senior-1",
        title: "Senior Agent",
        nodeType: "AGENT",
        x: 80,
        y: 120,
        baseUrl: "https://api.groq.com/openai/v1",
        apiKey: "",
        model: "llama-3.3-70b-versatile",
        systemPrompt: "You are a helpful AI assistant.",
        isSenior: true,
        toolUrl: "",
        toolMethod: "GET",
        toolHeadersJson: "{}",
        mcpServerUrl: "",
      },
      {
        id: "tool-1",
        title: "Twelve Data Quote",
        nodeType: "TOOL",
        x: 420,
        y: 120,
        baseUrl: "https://api.groq.com/openai/v1",
        apiKey: "",
        model: "",
        systemPrompt: "",
        isSenior: false,
        toolUrl: "https://api.twelvedata.com/quote?symbol=AAPL",
        toolMethod: "GET",
        toolHeadersJson: "{\"Authorization\": \"Bearer YOUR_KEY\"}",
        mcpServerUrl: "",
      },
    ],
    connections: [{ fromNodeId: "tool-1", toNodeId: "senior-1" }],
    indexHtml: "",
  },
  null,
  2,
);

export default function ZelConsole() {
  const router = useRouter();
  const [manifest, setManifest] = useState(SAMPLE);
  const [status, setStatus] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  async function publish() {
    setBusy(true);
    setStatus(null);
    try {
      const response = await fetch("/api/zel/projects", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: manifest,
      });
      const payload = (await response.json()) as {
        ok: boolean;
        error?: string;
        project?: { id: string };
      };
      if (payload.ok && payload.project) {
        setStatus(`✅ Published “${payload.project.id}”.`);
        router.refresh();
      } else {
        setStatus(`❌ ${payload.error ?? "Unknown error"}`);
      }
    } catch (error) {
      setStatus(
        `❌ ${error instanceof Error ? error.message : "Network error"}`,
      );
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="grid gap-6 lg:grid-cols-[minmax(0,1fr)_minmax(0,1fr)]">
      <div className="rounded-2xl border border-[#1B2436] bg-[#121826] p-5">
        <h3 className="text-xs font-bold uppercase tracking-[0.18em] text-[#8A94AD]">
          Project manifest
        </h3>
        <p className="mt-2 text-xs leading-relaxed text-[#8A94AD]">
          Paste the <code className="text-[#00E5A0]">project.json</code> that
          the Android studio writes to <code>filesDir/projects</code>. It is
          stored in PostgreSQL and rendered with the same bezier canvas as the
          mobile client.
        </p>
        <textarea
          value={manifest}
          onChange={(event) => setManifest(event.target.value)}
          spellCheck={false}
          className="mt-4 h-72 w-full resize-y rounded-xl border border-[#2C3A55] bg-[#0A0E1A] p-4 font-mono text-[11px] leading-relaxed text-[#F2F5FF] outline-none focus:border-[#00E5A0]"
        />
        <div className="mt-4 flex flex-wrap items-center gap-3">
          <button
            type="button"
            onClick={publish}
            disabled={busy}
            className="rounded-xl bg-[#00E5A0] px-5 py-2.5 text-sm font-bold text-black transition hover:bg-[#33f0b4] disabled:opacity-50"
          >
            {busy ? "Publishing…" : "Publish to console"}
          </button>
          <button
            type="button"
            onClick={() => setManifest(SAMPLE)}
            className="rounded-xl border border-[#2C3A55] px-5 py-2.5 text-sm font-semibold text-[#8A94AD] transition hover:border-[#00E5A0] hover:text-[#00E5A0]"
          >
            Reset sample
          </button>
          {status ? (
            <span className="text-xs text-[#8A94AD]">{status}</span>
          ) : null}
        </div>
      </div>

      <div className="rounded-2xl border border-[#1B2436] bg-[#121826] p-5">
        <h3 className="text-xs font-bold uppercase tracking-[0.18em] text-[#8A94AD]">
          Manifest contract
        </h3>
        <dl className="mt-4 space-y-3 text-xs">
          {[
            ["id", "Stable project identifier (UUID on device)."],
            ["name", "Human readable project name."],
            ["nodes[]", "AGENT, TOOL or MCP cards with canvas coordinates."],
            ["connections[]", "Directed { fromNodeId, toNodeId } wires."],
            ["indexHtml", "Generated static preview published to GitHub."],
          ].map(([term, description]) => (
            <div
              key={term}
              className="grid gap-1 border-b border-[#1B2436] pb-3 sm:grid-cols-[140px_minmax(0,1fr)]"
            >
              <dt className="font-mono text-[#00E5A0]">{term}</dt>
              <dd className="text-[#8A94AD]">{description}</dd>
            </div>
          ))}
        </dl>
        <p className="mt-4 text-xs leading-relaxed text-[#8A94AD]">
          Secrets never leave the device: the Android client keeps API keys in
          its private storage and only the manifest structure is mirrored to the
          console.
        </p>
      </div>
    </div>
  );
}
