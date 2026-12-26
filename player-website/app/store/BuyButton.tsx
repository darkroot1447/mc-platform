"use client";

import { useState } from "react";

interface Props {
  serverId: string | number;
  itemId: number;
}

export default function BuyButton({ serverId, itemId }: Props) {
  const [status, setStatus] = useState<"idle" | "loading" | "done" | "error">("idle");
  const [username, setUsername] = useState("");

  async function handleBuy() {
    const name = username.trim() || prompt("Your Minecraft username:") || "";
    if (!name) return;
    setUsername(name);
    setStatus("loading");
    try {
      // NOTE: this calls the Next.js API route below (app/api/checkout/route.ts)
      // which proxies to the backend, keeping BACKEND_API_URL server-side only.
      const res = await fetch("/api/checkout", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          server_id: serverId,
          item_id: itemId,
          player_uuid: crypto.randomUUID(), // demo only: a real flow would resolve the player's true UUID via Mojang API
          player_username: name,
        }),
      });
      if (!res.ok) throw new Error("checkout failed");
      setStatus("done");
    } catch {
      setStatus("error");
    }
  }

  if (status === "done") {
    return <span className="text-sm text-green-400">Purchased ✓</span>;
  }

  return (
    <button
      onClick={handleBuy}
      disabled={status === "loading"}
      className="rounded-md bg-brand-600 px-3 py-1.5 text-sm font-semibold hover:bg-brand-700 disabled:opacity-50"
    >
      {status === "loading" ? "Processing..." : status === "error" ? "Try again" : "Buy"}
    </button>
  );
}
