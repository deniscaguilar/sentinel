import { CORRELATION_ENRICHMENT_SERVICE_URL } from "@/lib/api/config";
import { authedJson } from "@/lib/api/http";
import { assertSiteBelongsToTenant } from "@/lib/api/tenant-guard";
import type { PagedResponse } from "@/lib/api/types";

export interface IncidentResponse {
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
}

export interface IncidentDetailResponse {
  incident: IncidentResponse;
  eventIds: string[];
}

export interface RuleConfigResponse {
  eventType: string;
  dedupWindowSeconds: number;
  minEventCount: number;
  metadataField: string | null;
  metadataMinValue: number | null;
}

const BASE = CORRELATION_ENRICHMENT_SERVICE_URL;

export async function listIncidents(
  siteId: string,
  tenantId: string,
  options: { status?: string; from?: string; to?: string; page?: number; size?: number } = {},
): Promise<PagedResponse<IncidentResponse>> {
  await assertSiteBelongsToTenant(siteId, tenantId);
  const params = new URLSearchParams({ site_id: siteId, page: String(options.page ?? 0), size: String(options.size ?? 20) });
  if (options.status) params.set("status", options.status);
  if (options.from) params.set("from", options.from);
  if (options.to) params.set("to", options.to);
  return authedJson(BASE, `/api/v1/incidents?${params.toString()}`);
}

export async function getIncident(incidentId: string): Promise<IncidentDetailResponse> {
  return authedJson(BASE, `/api/v1/incidents/${incidentId}`);
}

export async function listRuleConfigs(): Promise<RuleConfigResponse[]> {
  return authedJson(BASE, "/api/v1/rules");
}

export async function updateRuleConfig(
  eventType: string,
  dedupWindowSeconds: number,
  minEventCount: number,
  metadataField: string | null,
  metadataMinValue: number | null,
): Promise<RuleConfigResponse> {
  return authedJson(BASE, `/api/v1/rules/${eventType}`, {
    method: "PATCH",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ dedupWindowSeconds, minEventCount, metadataField, metadataMinValue }),
  });
}
