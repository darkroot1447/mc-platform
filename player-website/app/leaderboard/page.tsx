import { getBalanceLeaderboard, getPlaytimeLeaderboard, SERVER_ID } from "@/lib/api";

export const revalidate = 30;

function formatMinutes(min: number) {
  const hours = Math.floor(min / 60);
  const mins = min % 60;
  return `${hours}h ${mins}m`;
}

export default async function LeaderboardPage() {
  const [playtime, balance] = await Promise.all([
    getPlaytimeLeaderboard(SERVER_ID).catch(() => []),
    getBalanceLeaderboard(SERVER_ID).catch(() => []),
  ]);

  return (
    <div className="grid gap-8 sm:grid-cols-2">
      <section>
        <h2 className="mb-4 text-xl font-bold">⏱️ Top playtime</h2>
        <ol className="space-y-2">
          {playtime.map((entry, i) => (
            <li
              key={entry.username}
              className="flex items-center justify-between rounded-lg bg-gray-900 px-4 py-2"
            >
              <span>
                <span className="mr-2 text-gray-500">#{i + 1}</span>
                {entry.username}
              </span>
              <span className="font-mono text-sm text-brand-500">
                {formatMinutes(entry.value)}
              </span>
            </li>
          ))}
          {playtime.length === 0 && <p className="text-gray-500">No data yet.</p>}
        </ol>
      </section>

      <section>
        <h2 className="mb-4 text-xl font-bold">💰 Richest players</h2>
        <ol className="space-y-2">
          {balance.map((entry, i) => (
            <li
              key={entry.username}
              className="flex items-center justify-between rounded-lg bg-gray-900 px-4 py-2"
            >
              <span>
                <span className="mr-2 text-gray-500">#{i + 1}</span>
                {entry.username}
              </span>
              <span className="font-mono text-sm text-brand-500">
                {entry.value.toFixed(2)}
              </span>
            </li>
          ))}
          {balance.length === 0 && <p className="text-gray-500">No data yet.</p>}
        </ol>
      </section>
    </div>
  );
}
