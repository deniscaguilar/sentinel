import type { SiteResponse } from "@/lib/api/cameras";
import { listSitesForTenant } from "@/lib/api/tenant-guard";
import { requireSession, type SessionClaims } from "@/lib/session";

export interface PageContext {
  session: SessionClaims;
  sites: SiteResponse[];
  /** Site selecionado via `?site=`, ou o primeiro da lista, ou null se o tenant não tem nenhum site ainda. */
  siteId: string | null;
}

/** Helper comum a toda tela que opera "no contexto de um site selecionado" (specs/11-dashboard-spec.md, Tela 2). */
export async function getPageContext(searchParams: { site?: string }): Promise<PageContext> {
  const session = await requireSession();
  const sites = await listSitesForTenant(session.tenantId);
  const requested = searchParams.site;
  const siteId = requested && sites.some((s) => s.id === requested) ? requested : (sites[0]?.id ?? null);
  return { session, sites, siteId };
}
