"use client";

import { useState } from "react";

export default function IpCopyWidget({ ip, port }: { ip: string; port: number }) {
  const [copied, setCopied] = useState(false);
  const address = port === 25565 ? ip : `${ip}:${port}`;

  async function handleCopy() {
    await navigator.clipboard.writeText(address);
    setCopied(true);
    setTimeout(() => setCopied(false), 1500);
  }

  return (
    <button
      onClick={handleCopy}
      className="flex items-center gap-2 rounded-lg border border-gray-700 bg-gray-900 px-4 py-2 font-mono text-sm hover:border-brand-500"
      title="Click to copy server address"
    >
      {address}
      <span className="text-xs text-gray-500">{copied ? "Copied!" : "📋 copy"}</span>
    </button>
  );
}
