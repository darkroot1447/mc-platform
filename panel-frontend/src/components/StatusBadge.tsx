export default function StatusBadge({ status }: { status: string }) {
  const colors: Record<string, string> = {
    running: "bg-green-500/20 text-green-400 border-green-500/40",
    stopped: "bg-gray-500/20 text-gray-300 border-gray-500/40",
    creating: "bg-yellow-500/20 text-yellow-400 border-yellow-500/40",
    error: "bg-red-500/20 text-red-400 border-red-500/40",
  };
  const cls = colors[status] || colors.stopped;
  return (
    <span className={`rounded-full border px-2.5 py-0.5 text-xs font-medium ${cls}`}>
      {status}
    </span>
  );
}
