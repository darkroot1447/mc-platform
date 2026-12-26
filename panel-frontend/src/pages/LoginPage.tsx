import { FormEvent, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";

export default function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setError(null);
    try {
      await login(email, password);
      navigate("/");
    } catch (err: any) {
      setError(err?.response?.data?.detail || "Login failed");
    }
  }

  return (
    <div className="flex min-h-screen items-center justify-center bg-gray-950">
      <form onSubmit={handleSubmit} className="w-full max-w-sm space-y-4 rounded-xl bg-gray-900 p-8 shadow-xl">
        <h1 className="text-2xl font-bold text-brand-500">Sign in</h1>
        {error && <p className="text-sm text-red-400">{error}</p>}
        <input
          type="email"
          placeholder="Email"
          required
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          className="w-full rounded-md bg-gray-800 px-3 py-2 outline-none focus:ring-2 focus:ring-brand-500"
        />
        <input
          type="password"
          placeholder="Password"
          required
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          className="w-full rounded-md bg-gray-800 px-3 py-2 outline-none focus:ring-2 focus:ring-brand-500"
        />
        <button className="w-full rounded-md bg-brand-600 py-2 font-semibold hover:bg-brand-700">
          Sign in
        </button>
        <p className="text-sm text-gray-400">
          No account?{" "}
          <Link to="/register" className="text-brand-500 hover:underline">
            Register
          </Link>
        </p>
      </form>
    </div>
  );
}
