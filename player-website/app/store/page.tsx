import { getStoreItems, SERVER_ID } from "@/lib/api";
import BuyButton from "./BuyButton";

export const revalidate = 30;

export default async function StorePage() {
  const items = await getStoreItems(SERVER_ID).catch(() => []);

  return (
    <div>
      <h2 className="mb-6 text-xl font-bold">🛒 Server store</h2>
      <p className="mb-6 text-sm text-gray-400">
        Demo checkout only — no real payment provider is wired up. Clicking
        "Buy" calls the backend's mocked checkout endpoint, which creates an
        order and (if the server is online) delivers it in-game via RCON.
      </p>

      {items.length === 0 && (
        <p className="text-gray-500">No store items configured for this server yet.</p>
      )}

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {items.map((item) => (
          <div key={item.id} className="flex flex-col justify-between rounded-xl border border-gray-800 bg-gray-900 p-5">
            <div>
              <h3 className="text-lg font-semibold">{item.name}</h3>
              <p className="mt-1 text-sm text-gray-500">
                Grants: <code className="text-gray-400">{item.command_on_purchase}</code>
              </p>
            </div>
            <div className="mt-4 flex items-center justify-between">
              <span className="text-brand-500 font-mono">{item.price.toFixed(2)} ₺</span>
              <BuyButton serverId={SERVER_ID} itemId={item.id} />
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
