import { Link } from "react-router-dom";
import { useAuth } from "../context/AuthContext";

export default function NavBar() {
  const { logout } = useAuth();
  return (
    <nav className="flex items-center justify-between bg-gray-900 px-6 py-4 border-b border-gray-800">
      <Link to="/" className="text-xl font-bold text-brand-500">
        MC Platform Panel
      </Link>
      <button
        onClick={logout}
        className="rounded-md bg-gray-800 px-3 py-1.5 text-sm hover:bg-gray-700"
      >
        Log out
      </button>
    </nav>
  );
}
