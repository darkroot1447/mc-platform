import { FormEvent, useState } from "react";
import { useNavigate } from "react-router-dom";
import { apiClient } from "../api/client";
import NavBar from "../components/NavBar";

export default function CreateServerPage() {
  const navigate = useNavigate();
  const [name, setName] = useState("");
  const [subdomain, setSubdomain] = useState("");
  const [version, setVersion] = useState("1.20.4");
  const [ram, setRam] = useState(2048);
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await apiClient.post("/servers", {
        name,
        subdomain,
        mc_version: version,
        ram_mb: ram,
      });
      navigate("/");
    } catch (err: any) {
      setError(err?.response?.data?.detail || "Failed to create server");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="min-h-screen bg-gray-950">
      <NavBar />
      <div className="mx-auto max-w-lg p-6">
        <h2 className="mb-6 text-xl font-semibold">Create a new server</h2>
        <form onSubmit={handleSubmit} className="space-y-4 rounded-xl bg-gray-900 p-6 shadow">
          {error && <p className="text-sm text-red-400">{error}</p>}

          <div>
            <label className="mb-1 block text-sm text-gray-400">Server name</label>
            <input
              required
              value={name}
              onChange={(e) => setName(e.target.value)}
              className="w-full rounded-md bg-gray-800 px-3 py-2 outline-none focus:ring-2 focus:ring-brand-500"
              placeholder="My Survival Server"
            />
          </div>

          <div>
            <label className="mb-1 block text-sm text-gray-400">
              Subdomain (used for routing, e.g. myserver.panel.com)
            </label>
            <input
              required
              pattern="[a-z0-9-]+"
              value={subdomain}
              onChange={(e) => setSubdomain(e.target.value)}
              className="w-full rounded-md bg-gray-800 px-3 py-2 outline-none focus:ring-2 focus:ring-brand-500"
              placeholder="myserver"
            />
          </div>

          <div>
            <label className="mb-1 block text-sm text-gray-400">Minecraft (Paper) version</label>
            <select
              value={version}
              onChange={(e) => setVersion(e.target.value)}
              className="w-full rounded-md bg-gray-800 px-3 py-2 outline-none focus:ring-2 focus:ring-brand-500"
            >
              <option value="1.20.4">1.20.4</option>
              <option value="1.20.1">1.20.1</option>
              <option value="1.19.4">1.19.4</option>
              <option value="1.18.2">1.18.2</option>
            </select>
          </div>

          <div>
            <label className="mb-1 block text-sm text-gray-400">RAM (MB)</label>
            <input
              type="number"
              min={512}
              max={16384}
              step={256}
              value={ram}
              onChange={(e) => setRam(parseInt(e.target.value, 10))}
              className="w-full rounded-md bg-gray-800 px-3 py-2 outline-none focus:ring-2 focus:ring-brand-500"
            />
          </div>

          <button
            disabled={submitting}
            className="w-full rounded-md bg-brand-600 py-2 font-semibold hover:bg-brand-700 disabled:opacity-50"
          >
            {submitting ? "Creating..." : "Create server"}
          </button>
        </form>
      </div>
    </div>
  );
}
