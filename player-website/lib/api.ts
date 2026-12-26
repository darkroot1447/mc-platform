// Server-side fetch helpers against the panel-backend public API
// (see panel-backend/app/api/public.py). These run in Next.js server
// components / route handlers, so BACKEND_API_URL can point at the
// internal docker-compose service name (e.g. http://panel-backend:8000).

const BASE_URL = process.env.BACKEND_API_URL || "http://localhost:8000";

export const SERVER_ID = process.env.NEXT_PUBLIC_SERVER_ID || "1";

export interface ServerStatus {
  id: number;
  name: string;
  subdomain: string;
  ip: string;
  port: number;
  mc_version: string;
  online: boolean;
  player_count: number;
  players: string[];
}

export interface LeaderboardEntry {
  username: string;
  value: number;
}

export interface StoreItem {
  id: number;
  server_id: number;
  name: string;
  price: number;
  command_on_purchase: string;
}

async function getJson<T>(path: string, revalidateSeconds = 5): Promise<T> {
  const res = await fetch(`${BASE_URL}${path}`, {
    next: { revalidate: revalidateSeconds },
  });
  if (!res.ok) {
    throw new Error(`Backend request failed: ${path} -> ${res.status}`);
  }
  return res.json();
}

export function getServerStatus(serverId: string | number) {
  return getJson<ServerStatus>(`/api/public/servers/${serverId}/status`, 5);
}

export function getPlaytimeLeaderboard(serverId: string | number, limit = 10) {
  return getJson<LeaderboardEntry[]>(
    `/api/public/servers/${serverId}/leaderboard/playtime?limit=${limit}`,
    30
  );
}

export function getBalanceLeaderboard(serverId: string | number, limit = 10) {
  return getJson<LeaderboardEntry[]>(
    `/api/public/servers/${serverId}/leaderboard/balance?limit=${limit}`,
    30
  );
}

export function getStoreItems(serverId: string | number) {
  return getJson<StoreItem[]>(`/api/public/servers/${serverId}/store`, 30);
}

export async function checkout(
  serverId: string | number,
  itemId: number,
  playerUuid: string,
  playerUsername: string
) {
  const res = await fetch(`${BASE_URL}/api/public/servers/${serverId}/store/checkout`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ item_id: itemId, player_uuid: playerUuid, player_username: playerUsername }),
  });
  if (!res.ok) {
    throw new Error(`Checkout failed: ${res.status}`);
  }
  return res.json();
}
