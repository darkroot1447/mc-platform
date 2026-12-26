import { FormEvent, useEffect, useRef, useState } from "react";
import { useParams } from "react-router-dom";
import { Terminal } from "xterm";
import { FitAddon } from "xterm-addon-fit";
import "xterm/css/xterm.css";
import { apiClient, websocketUrl } from "../api/client";
import NavBar from "../components/NavBar";

export default function ConsolePage() {
  const { id } = useParams<{ id: string }>();
  const terminalContainerRef = useRef<HTMLDivElement | null>(null);
  const terminalRef = useRef<Terminal | null>(null);
  const socketRef = useRef<WebSocket | null>(null);
  const [command, setCommand] = useState("");
  const [lastResponse, setLastResponse] = useState<string>("");

  useEffect(() => {
    if (!terminalContainerRef.current || !id) return;

    const term = new Terminal({
      convertEol: true,
      fontSize: 13,
      theme: { background: "#0b0f19" },
    });
    const fitAddon = new FitAddon();
    term.loadAddon(fitAddon);
    term.open(terminalContainerRef.current);
    fitAddon.fit();
    terminalRef.current = term;

    const socket = new WebSocket(websocketUrl(`/servers/${id}/console/ws`));
    socket.onmessage = (event) => term.writeln(event.data);
    socket.onerror = () => term.writeln("\r\n[websocket error]");
    socket.onclose = () => term.writeln("\r\n[console disconnected]");
    socketRef.current = socket;

    const handleResize = () => fitAddon.fit();
    window.addEventListener("resize", handleResize);

    return () => {
      window.removeEventListener("resize", handleResize);
      socket.close();
      term.dispose();
    };
  }, [id]);

  async function handleSendCommand(e: FormEvent) {
    e.preventDefault();
    if (!command.trim() || !id) return;
    const { data } = await apiClient.post(`/servers/${id}/console/command`, { command });
    setLastResponse(data.response);
    terminalRef.current?.writeln(`\r\n> ${command}\r\n${data.response}`);
    setCommand("");
  }

  return (
    <div className="min-h-screen bg-gray-950">
      <NavBar />
      <div className="mx-auto max-w-5xl p-6">
        <h2 className="mb-4 text-xl font-semibold">Live console — server #{id}</h2>
        <div
          ref={terminalContainerRef}
          className="h-[480px] w-full overflow-hidden rounded-xl border border-gray-800 bg-[#0b0f19] p-2"
        />
        <form onSubmit={handleSendCommand} className="mt-4 flex gap-2">
          <input
            value={command}
            onChange={(e) => setCommand(e.target.value)}
            placeholder="Type an RCON command, e.g. papi-online"
            className="flex-1 rounded-md bg-gray-800 px-3 py-2 font-mono text-sm outline-none focus:ring-2 focus:ring-brand-500"
          />
          <button className="rounded-md bg-brand-600 px-4 py-2 font-semibold hover:bg-brand-700">
            Send
          </button>
        </form>
        {lastResponse && (
          <p className="mt-2 text-xs text-gray-500">Last RCON response: {lastResponse}</p>
        )}
      </div>
    </div>
  );
}
