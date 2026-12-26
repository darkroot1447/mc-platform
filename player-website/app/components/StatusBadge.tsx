export default function StatusBadge({ online }: { online: boolean }) {
  return (
    <span
      className={`inline-flex items-center gap-2 rounded-full border px-3 py-1 text-sm font-medium ${
        online
          ? "border-green-500/40 bg-green-500/10 text-green-400"
          : "border-gray-500/40 bg-gray-500/10 text-gray-400"
      }`}
    >
      <span className={`h-2 w-2 rounded-full ${online ? "bg-green-400" : "bg-gray-500"}`} />
      {online ? "Online" : "Offline"}
    </span>
  );
}
