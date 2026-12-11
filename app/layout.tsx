import type { Metadata } from "next";
import type { ReactNode } from "react";
import "./globals.css";

export const metadata: Metadata = {
  title: "Zel Agentic Studio — 3D node-based AI agent builder",
  description:
    "Native Android client and companion console for Zel Agentic Studio: drag Agents, Tools and MCP servers onto an infinite 3D canvas and let the Senior Agent orchestrate the run.",
};

export default function RootLayout({ children }: { children: ReactNode }) {
  return (
    <html lang="en">
      <body className="bg-[#0A0E1A] text-[#F2F5FF] antialiased">{children}</body>
    </html>
  );
}
