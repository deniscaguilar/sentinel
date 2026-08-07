import { ANALYTICS_API_SERVICE_URL } from "@/lib/api/config";
import { authedFetch, authedJson, BackendError } from "@/lib/api/http";
import { assertSiteBelongsToTenant } from "@/lib/api/tenant-guard";

export interface SummaryResponse {
  siteId: string;
  from: string;
  to: string;
  totalIncidents: number;
  incidentsByType: Record<string, number>;
  incidentsByStatus: Record<string, number>;
  totalAlerts: number;
  alertsByStatus: Record<string, number>;
}

export interface PeopleFlowPointResponse {
  timestamp: string;
  cameraId: string;
  count: number;
}

export interface RecentIncidentResponse {
  id: string;
  incidentType: string;
  siteId: string;
  cameraId: string;
  firstEventAt: string;
  lastEventAt: string;
  eventCount: number;
  status: string;
  metadata: Record<string, unknown>;
  alertedAt: string | null;
  mediaViewUrl: string | null;
}

export interface HistoricalQueryStartResponse {
  queryExecutionId: string;
  status: string;
}

export interface HistoricalQueryResultResponse {
  queryExecutionId: string;
  status: string;
  columns: string[];
  rows: Record<string, string>[];
  failureReason: string | null;
}

const BASE = ANALYTICS_API_SERVICE_URL;

export async function getSummary(siteId: string, tenantId: string, from: string, to: string): Promise<SummaryResponse> {
  await assertSiteBelongsToTenant(siteId, tenantId);
  return authedJson(BASE, `/api/v1/analytics/summary?site_id=${siteId}&from=${from}&to=${to}`);
}

export async function getPeopleFlow(
  siteId: string,
  tenantId: string,
  from: string,
  to: string,
  cameraId?: string,
): Promise<PeopleFlowPointResponse[]> {
  await assertSiteBelongsToTenant(siteId, tenantId);
  const cameraParam = cameraId ? `&camera_id=${cameraId}` : "";
  return authedJson(BASE, `/api/v1/analytics/people-flow?site_id=${siteId}&from=${from}&to=${to}${cameraParam}`);
}

export async function listRecentIncidents(
  siteId: string,
  tenantId: string,
  limit = 20,
): Promise<RecentIncidentResponse[]> {
  await assertSiteBelongsToTenant(siteId, tenantId);
  return authedJson(BASE, `/api/v1/analytics/incidents/recent?site_id=${siteId}&limit=${limit}`);
}

export async function exportIncidentsCsv(
  siteId: string,
  tenantId: string,
  from: string,
  to: string,
): Promise<string> {
  await assertSiteBelongsToTenant(siteId, tenantId);
  const response = await authedFetch(
    BASE,
    `/api/v1/analytics/export?site_id=${siteId}&from=${from}&to=${to}&format=csv`,
    {},
    { onUnauthenticated: "throw" },
  );
  if (!response.ok) {
    throw new BackendError(response.status, await response.text());
  }
  return response.text();
}

/** Chamado a partir de um Route Handler (app/api/dashboard/historical-query) — nunca de um Server Component. */
export async function startHistoricalQuery(
  siteId: string,
  tenantId: string,
  from: string,
  to: string,
): Promise<HistoricalQueryStartResponse> {
  await assertSiteBelongsToTenant(siteId, tenantId);
  return authedJson(
    BASE,
    `/api/v1/analytics/historical/query?site_id=${siteId}&from=${from}&to=${to}`,
    { method: "POST" },
    { onUnauthenticated: "throw" },
  );
}

/** Consumido pelo Route Handler de polling (app/api/dashboard/historical-query/[id]) — sem guard de tenant aqui porque quem já validou foi o start. */
export async function getHistoricalQueryResult(queryExecutionId: string): Promise<HistoricalQueryResultResponse> {
  return authedJson(BASE, `/api/v1/analytics/historical/query/${queryExecutionId}`, undefined, {
    onUnauthenticated: "throw",
  });
}
