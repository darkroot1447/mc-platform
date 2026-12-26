import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { apiClient } from "../api/client";
import NavBar from "../components/NavBar";
import StatusBadge from "../components/StatusBadge";

interface ServerSummary {
  id: number;
  name: string;
  subdomain: string;
  status: string;
  mc_version: string;
  ram_mb: number;
  port: number;
}

export default function DashboardPage() {
  const [servers, setServers] = useState<ServerSummary[]>([]);
  const [loading, setLoading] = useState(true);

  async function loadServers() {
    setLoading(true);
    const { data } = await apiClient.get("/servers");
    setServers(data);
    setLoading(false);
  }

  useEffect(() => {
    loadServers();
  }, []);

  async function handleStart(id: number) {
    await apiClient.post(`/servers/${id}/start`);
    loadServers();
  }

  async function handleStop(id: number) {
    await apiClient.post(`/servers/${id}/stop`);
    loadServers();
  }

  async function handleDelete(id: number) {
    if (!confirm("Delete this server and its container? This cannot be undone.")) return;
    await apiClient.delete(`/servers/${id}`);
    loadServers();
  }

  return (
    <div className="min-h-screen bg-gray-950">
      <NavBar />
      <div className="mx-auto max-w-5xl p-6">
        <div className="mb-6 flex items-center justify-between">
          <h2 className="text-xl font-semibold">Your servers</h2>
          <Link
            to="/servers/new"
            className="rounded-md bg-brand-600 px-4 py-2 font-semibold hover:bg-brand-700"
          >
            + Create server
          </Link>
        </div>

        {loading && <p className="text-gray-400">Loading...</p>}
        {!loading && servers.length === 0 && (
          <p className="text-gray-400">No servers yet. Create your first one!</p>
        )}

        <div className="grid gap-4">
          {servers.map((s) => (
            <div
              key={s.id}
              className="flex items-center justify-between rounded-xl bg-gray-900 p-5 shadow"
            >
              <div>
                <div className="flex items-center gap-3">
                  <h3 className="text-lg font-bold">{s.name}</h3>
                  <StatusBadge status={s.status} />
                </div>
                <p className="text-sm text-gray-400">
                  {s.subdomain} · Paper {s.mc_version} · {s.ram_mb}MB RAM · port {s.port}
                </p>
              </div>
              <div className="flex gap-2">
                <Link
                  to={`/servers/${s.id}/console`}
                  className="rounded-md bg-gray-800 px-3 py-1.5 text-sm hover:bg-gray-700"
                >
                  Console
                </Link>
                <Link
                  to={`/servers/${s.id}/files`}
                  className="rounded-md bg-gray-800 px-3 py-1.5 text-sm hover:bg-gray-700"
                >
                  Files
                </Link>
                {s.status === "running" ? (
                  <button
                    onClick={() => handleStop(s.id)}
                    className="rounded-md bg-yellow-700 px-3 py-1.5 text-sm hover:bg-yellow-600"
                  >
                    Stop
                  </button>
                ) : (
                  <button
                    onClick={() => handleStart(s.id)}
                    className="rounded-md bg-brand-600 px-3 py-1.5 text-sm hover:bg-brand-700"
                  >
                    Start
                  </button>
                )}
                <button
                  onClick={() => handleDelete(s.id)}
                  className="rounded-md bg-red-800 px-3 py-1.5 text-sm hover:bg-red-700"
                >
                  Delete
                </button>
              </div>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
