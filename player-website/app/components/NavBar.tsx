import Link from "next/link";

export default function NavBar() {
  return (
    <nav className="border-b border-gray-800 bg-gray-950/80 backdrop-blur">
      <div className="mx-auto flex max-w-5xl items-center justify-between px-4 py-4">
        <Link href="/" className="text-xl font-bold text-brand-500">
          ⛏️ MC Platform
        </Link>
        <div className="flex gap-6 text-sm">
          <Link href="/" className="hover:text-brand-500">
            Home
          </Link>
          <Link href="/leaderboard" className="hover:text-brand-500">
            Leaderboard
          </Link>
          <Link href="/store" className="hover:text-brand-500">
            Store
          </Link>
        </div>
      </div>
    </nav>
  );
}
