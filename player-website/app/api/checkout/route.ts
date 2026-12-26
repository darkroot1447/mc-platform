import { NextRequest, NextResponse } from "next/server";
import { checkout } from "@/lib/api";

// Thin server-side proxy so the client never needs to know BACKEND_API_URL
// (which, in docker-compose, is an internal service name not reachable
// from the browser).
export async function POST(req: NextRequest) {
  const body = await req.json();
  const { server_id, item_id, player_uuid, player_username } = body;

  try {
    const order = await checkout(server_id, item_id, player_uuid, player_username);
    return NextResponse.json(order);
  } catch (err) {
    return NextResponse.json({ error: "Checkout failed" }, { status: 502 });
  }
}
