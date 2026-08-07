import { Nav } from "@/components/nav";
import { SiteSelector } from "@/components/site-selector";
import { listSitesForTenant } from "@/lib/api/tenant-guard";
import { requireSession } from "@/lib/session";

export default async function DashboardLayout({ children }: LayoutProps<"/">) {
  const session = await requireSession();
  const sites = await listSitesForTenant(session.tenantId);

  return (
    <div className="flex min-h-screen flex-col">
      <Nav email={session.email} role={session.role} />
      <div className="border-b border-zinc-200 bg-zinc-100/60">
        <div className="mx-auto flex max-w-6xl items-center gap-2 px-4 py-2 text-sm text-zinc-600">
          <span>Site:</span>
          <SiteSelector sites={sites} />
        </div>
      </div>
      <main className="mx-auto w-full max-w-6xl flex-1 px-4 py-6">{children}</main>
    </div>
  );
}
