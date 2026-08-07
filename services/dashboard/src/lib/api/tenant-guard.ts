import { cache } from "react";

import { listAllGateways, listAllSites } from "@/lib/api/cameras";

export class ForbiddenTenantError extends Error {
  constructor(kind: "site" | "gateway", id: string) {
    super(`${kind} ${id} não pertence ao tenant da sessão`);
  }
}

/**
 * GET /api/v1/sites e /api/v1/gateways do camera-management-service não são
 * escopados por tenant (specs/11-dashboard-spec.md, "Isolamento por tenant nos
 * serviços que ainda não o conhecem") — o reforço fica aqui, no dashboard, sem
 * mexer nos 5 serviços que ainda não conhecem tenant_id. `cache()` deduplica a
 * busca da lista completa dentro da mesma requisição (várias chamadas de guard
 * numa mesma página não batem várias vezes no camera-management-service).
 */
const fetchAllSites = cache(async () => listAllSites());
const fetchAllGateways = cache(async () => listAllGateways());

export async function assertSiteBelongsToTenant(siteId: string, tenantId: string): Promise<void> {
  const sites = await fetchAllSites();
  const site = sites.content.find((s) => s.id === siteId);
  if (!site || site.tenantId !== tenantId) {
    throw new ForbiddenTenantError("site", siteId);
  }
}

export async function assertGatewayBelongsToTenant(gatewayId: string, tenantId: string): Promise<void> {
  const gateways = await fetchAllGateways();
  const gateway = gateways.content.find((g) => g.id === gatewayId);
  if (!gateway || gateway.tenantId !== tenantId) {
    throw new ForbiddenTenantError("gateway", gatewayId);
  }
}

/** Sites do tenant da sessão — usado pelo seletor de site e pelas telas de administração. */
export async function listSitesForTenant(tenantId: string) {
  const sites = await fetchAllSites();
  return sites.content.filter((s) => s.tenantId === tenantId);
}

export async function listGatewaysForTenant(tenantId: string) {
  const gateways = await fetchAllGateways();
  return gateways.content.filter((g) => g.tenantId === tenantId);
}
