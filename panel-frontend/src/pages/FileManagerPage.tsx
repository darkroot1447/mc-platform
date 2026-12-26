import { useEffect, useState } from "react";
import { useParams } from "react-router-dom";
import { apiClient } from "../api/client";
import NavBar from "../components/NavBar";

interface FileEntry {
  name: string;
  path: string;
  is_dir: boolean;
  size: number | null;
}

export default function FileManagerPage() {
  const { id } = useParams<{ id: string }>();
  const [currentPath, setCurrentPath] = useState("");
  const [entries, setEntries] = useState<FileEntry[]>([]);
  const [selectedContent, setSelectedContent] = useState<string | null>(null);
  const [selectedPath, setSelectedPath] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  async function load(path: string) {
    setError(null);
    try {
      const { data } = await apiClient.get(`/servers/${id}/files`, { params: { path } });
      setEntries(data.entries);
      setCurrentPath(path);
    } catch (err: any) {
      setError(err?.response?.data?.detail || "Failed to load directory");
    }
  }

  useEffect(() => {
    if (id) load("");
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [id]);

  async function openFile(entry: FileEntry) {
    if (entry.is_dir) {
      load(entry.path);
      return;
    }
    const { data } = await apiClient.get(`/servers/${id}/files/content`, {
      params: { path: entry.path },
    });
    setSelectedPath(entry.path);
    setSelectedContent(data.content);
  }

  async function saveFile() {
    if (!selectedPath || selectedContent === null) return;
    await apiClient.put(`/servers/${id}/files/content`, {
      path: selectedPath,
      content: selectedContent,
    });
    alert("Saved.");
  }

  function goUp() {
    const parts = currentPath.split("/").filter(Boolean);
    parts.pop();
    load(parts.join("/"));
  }

  return (
    <div className="min-h-screen bg-gray-950">
      <NavBar />
      <div className="mx-auto max-w-5xl p-6">
        <h2 className="mb-4 text-xl font-semibold">File manager — server #{id}</h2>
        <p className="mb-2 text-sm text-gray-400">Path: /{currentPath}</p>
        {error && <p className="mb-2 text-sm text-red-400">{error}</p>}

        <div className="grid grid-cols-2 gap-4">
          <div className="rounded-xl bg-gray-900 p-4">
            <button
              onClick={goUp}
              disabled={!currentPath}
              className="mb-2 text-sm text-brand-500 hover:underline disabled:opacity-40"
            >
              .. (up)
            </button>
            <ul className="divide-y divide-gray-800">
              {entries.map((entry) => (
                <li key={entry.path}>
                  <button
                    onClick={() => openFile(entry)}
                    className="flex w-full items-center justify-between py-2 text-left hover:text-brand-500"
                  >
                    <span>{entry.is_dir ? "📁" : "📄"} {entry.name}</span>
                    {!entry.is_dir && (
                      <span className="text-xs text-gray-500">{entry.size} B</span>
                    )}
                  </button>
                </li>
              ))}
            </ul>
          </div>

          <div className="rounded-xl bg-gray-900 p-4">
            {selectedPath ? (
              <>
                <p className="mb-2 text-sm text-gray-400">Editing: {selectedPath}</p>
                <textarea
                  value={selectedContent ?? ""}
                  onChange={(e) => setSelectedContent(e.target.value)}
                  className="h-80 w-full rounded-md bg-gray-800 p-2 font-mono text-xs outline-none"
                />
                <button
                  onClick={saveFile}
                  className="mt-2 rounded-md bg-brand-600 px-3 py-1.5 text-sm hover:bg-brand-700"
                >
                  Save
                </button>
              </>
            ) : (
              <p className="text-gray-500">Select a file to view/edit its contents.</p>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
