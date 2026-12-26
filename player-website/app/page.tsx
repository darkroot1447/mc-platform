import { getServerStatus, SERVER_ID } from "@/lib/api";
import StatusBadge from "./components/StatusBadge";
import IpCopyWidget from "./components/IpCopyWidget";

export const revalidate = 5;

export default async function HomePage() {
  let status;
  try {
    status = await getServerStatus(SERVER_ID);
  } catch {
    status = null;
  }

  if (!status) {
    return (
      <div className="rounded-xl border border-gray-800 bg-gray-900 p-8 text-center text-gray-400">
        Could not reach the server status API. Is panel-backend running?
      </div>
    );
  }

  return (
    <div className="space-y-8">
      <section className="rounded-2xl border border-gray-800 bg-gray-900 p-8">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <h1 className="text-3xl font-bold">{status.name}</h1>
            <p className="mt-1 text-gray-400">Paper {status.mc_version}</p>
          </div>
          <StatusBadge online={status.online} />
        </div>

        <div className="mt-6 flex flex-wrap items-center gap-4">
          <IpCopyWidget ip={status.ip} port={status.port} />
          <span className="text-sm text-gray-400">
            {status.player_count} player{status.player_count === 1 ? "" : "s"} online
          </span>
        </div>

        {status.players.length > 0 && (
          <div className="mt-4 flex flex-wrap gap-2">
            {status.players.map((name) => (
              <span
                key={name}
                className="rounded-full bg-gray-800 px-3 py-1 text-xs text-gray-200"
              >
                {name}
              </span>
            ))}
          </div>
        )}
      </section>

      <section className="grid gap-4 sm:grid-cols-2">
        <a
          href="/leaderboard"
          className="rounded-xl border border-gray-800 bg-gray-900 p-6 transition hover:border-brand-500"
        >
          <h2 className="text-lg font-semibold">🏆 Leaderboard</h2>
          <p className="mt-1 text-sm text-gray-400">
            See who has played the most and who is the richest.
          </p>
        </a>
        <a
          href="/store"
          className="rounded-xl border border-gray-800 bg-gray-900 p-6 transition hover:border-brand-500"
        >
          <h2 className="text-lg font-semibold">🛒 Store</h2>
          <p className="mt-1 text-sm text-gray-400">
            Support the server and grab a few perks.
          </p>
        </a>
      </section>
    </div>
  );
}
