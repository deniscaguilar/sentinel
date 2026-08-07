import Link from "next/link";

import { logoutAction } from "@/lib/actions/auth-actions";
import type { Role } from "@/lib/session";

const NAV_LINKS: { href: string; label: string }[] = [
  { href: "/", label: "Overview" },
  { href: "/incidents", label: "Incidentes" },
  { href: "/alerts", label: "Alertas" },
  { href: "/fleet", label: "Fleet" },
  { href: "/reports", label: "Relatórios" },
];

const ADMIN_SECTION_LINKS: { href: string; label: string; roles: Role[] }[] = [
  { href: "/admin/sites", label: "Sites e câmeras", roles: ["ADMIN", "OPERADOR"] },
  { href: "/admin/rules", label: "Regras", roles: ["ADMIN", "OPERADOR", "VISUALIZADOR"] },
  { href: "/admin/users", label: "Usuários", roles: ["ADMIN"] },
  { href: "/admin/audit", label: "Auditoria", roles: ["ADMIN"] },
];

export function Nav({ email, role }: { email: string; role: Role }) {
  const adminLinks = ADMIN_SECTION_LINKS.filter((link) => link.roles.includes(role));

  return (
    <header className="border-b border-zinc-200 bg-white">
      <div className="mx-auto flex max-w-6xl flex-wrap items-center gap-x-6 gap-y-2 px-4 py-3">
        <Link href="/" className="text-sm font-semibold text-zinc-900">
          Sentinel
        </Link>
        <nav className="flex flex-wrap gap-4 text-sm text-zinc-600">
          {NAV_LINKS.map((link) => (
            <Link key={link.href} href={link.href} className="hover:text-zinc-900">
              {link.label}
            </Link>
          ))}
          {adminLinks.length > 0 ? (
            <span className="flex gap-4 border-l border-zinc-200 pl-4">
              {adminLinks.map((link) => (
                <Link key={link.href} href={link.href} className="hover:text-zinc-900">
                  {link.label}
                </Link>
              ))}
            </span>
          ) : null}
        </nav>
        <div className="ml-auto flex items-center gap-3 text-sm text-zinc-500">
          <span>
            {email} · {role}
          </span>
          <form action={logoutAction}>
            <button type="submit" className="text-zinc-500 underline hover:text-zinc-900">
              Sair
            </button>
          </form>
        </div>
      </div>
    </header>
  );
}
