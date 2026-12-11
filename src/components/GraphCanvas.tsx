import type { ZelAgentNode, ZelConnection } from "@/db/schema";

type GraphCanvasProps = {
  nodes: ZelAgentNode[];
  connections: ZelConnection[];
  height?: number;
};

const NODE_WIDTH = 140;
const NODE_HEIGHT = 80;

function nodeColor(node: ZelAgentNode): string {
  if (node.isSenior) return "#FFD700";
  if (node.nodeType === "TOOL") return "#7C4DFF";
  if (node.nodeType === "MCP") return "#00BFFF";
  return "#00E5A0";
}

/**
 * Server rendered twin of the Android canvas: the same bezier wires, the same
 * neon node palette and the same 140x80 node cards.
 */
export default function GraphCanvas({
  nodes,
  connections,
  height = 420,
}: GraphCanvasProps) {
  if (nodes.length === 0) {
    return (
      <div
        className="flex items-center justify-center rounded-2xl border border-[#1B2436] bg-[#121826] text-sm text-[#8A94AD]"
        style={{ height }}
      >
        This project has no nodes yet.
      </div>
    );
  }

  const maxX = Math.max(...nodes.map((node) => node.x + NODE_WIDTH), 600);
  const maxY = Math.max(...nodes.map((node) => node.y + NODE_HEIGHT), 320);
  const viewWidth = Math.ceil(maxX + 80);
  const viewHeight = Math.ceil(maxY + 80);

  return (
    <div className="overflow-x-auto rounded-2xl border border-[#1B2436] bg-[#0A0E1A] p-4">
      <svg
        viewBox={`0 0 ${viewWidth} ${viewHeight}`}
        width="100%"
        height={height}
        xmlns="http://www.w3.org/2000/svg"
        role="img"
        aria-label="Zel agent graph"
      >
        <defs>
          <filter id="zel-glow" x="-50%" y="-50%" width="200%" height="200%">
            <feGaussianBlur stdDeviation="4" result="blur" />
            <feMerge>
              <feMergeNode in="blur" />
              <feMergeNode in="SourceGraphic" />
            </feMerge>
          </filter>
        </defs>

        {connections.map((connection) => {
          const from = nodes.find((node) => node.id === connection.fromNodeId);
          const to = nodes.find((node) => node.id === connection.toNodeId);
          if (!from || !to) return null;
          const x1 = from.x + NODE_WIDTH;
          const y1 = from.y + NODE_HEIGHT / 2;
          const x2 = to.x;
          const y2 = to.y + NODE_HEIGHT / 2;
          const control = (x1 - x2) / 2;
          return (
            <path
              key={`${connection.fromNodeId}-${connection.toNodeId}`}
              d={`M ${x1} ${y1} C ${x1 - control} ${y1}, ${x2 + control} ${y2}, ${x2} ${y2}`}
              fill="none"
              stroke="#00E5A0"
              strokeWidth={3}
              filter="url(#zel-glow)"
            />
          );
        })}

        {nodes.map((node) => {
          const color = nodeColor(node);
          return (
            <g key={node.id}>
              <rect
                x={node.x}
                y={node.y}
                width={NODE_WIDTH}
                height={NODE_HEIGHT}
                rx={12}
                fill="#121826"
                stroke={color}
                strokeWidth={2}
              />
              <text
                x={node.x + 12}
                y={node.y + 30}
                fill="#FFFFFF"
                fontSize={14}
                fontWeight={700}
                fontFamily="system-ui, sans-serif"
              >
                {node.title.length > 18
                  ? `${node.title.slice(0, 18)}…`
                  : node.title}
              </text>
              <text
                x={node.x + 12}
                y={node.y + 52}
                fill={color}
                fontSize={11}
                fontFamily="system-ui, sans-serif"
              >
                {node.nodeType}
                {node.isSenior ? " · SENIOR" : ""}
              </text>
            </g>
          );
        })}
      </svg>
    </div>
  );
}
