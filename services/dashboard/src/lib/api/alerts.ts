import { ALERTING_SERVICE_URL } from "@/lib/api/config";
import { authedJson } from "@/lib/api/http";
import { assertSiteBelongsToTenant } from "@/lib/api/tenant-guard";
import type { PagedResponse } from "@/lib/api/types";

export interface AlertResponse {
  id: string;
  incidentId: string;
  siteId: string;
  channel: string;
  recipient: string;
  status: string;
  sentAt: string;
  acknowledgedAt: string | null;
  acknowledgedBy: string | null;
}

export interface NotificationRuleResponse {
  id: string;
  siteId: string;
  incidentType: string;
  channel: string;
  recipients: string[];
}

const BASE = ALERTING_SERVICE_URL;

export async function listAlerts(
  siteId: string,
  tenantId: string,
  options: { status?: string; from?: string; to?: string; page?: number; size?: number } = {},
): Promise<PagedResponse<AlertResponse>> {
  await assertSiteBelongsToTenant(siteId, tenantId);
  const params = new URLSearchParams({ site_id: siteId, page: String(options.page ?? 0), size: String(options.size ?? 20) });
  if (options.status) params.set("status", options.status);
  if (options.from) params.set("from", options.from);
  if (options.to) params.set("to", options.to);
  return authedJson(BASE, `/api/v1/alerts?${params.toString()}`);
}

export async function acknowledgeAlert(alertId: string): Promise<AlertResponse> {
  return authedJson(BASE, `/api/v1/alerts/${alertId}/acknowledge`, { method: "PATCH" });
}

export async function listNotificationRules(siteId: string, tenantId: string): Promise<NotificationRuleResponse[]> {
  await assertSiteBelongsToTenant(siteId, tenantId);
  return authedJson(BASE, `/api/v1/notification-rules?site_id=${siteId}`);
}

export async function createNotificationRule(
  siteId: string,
  tenantId: string,
  incidentType: string,
  channel: string,
  recipients: string[],
): Promise<NotificationRuleResponse> {
  await assertSiteBelongsToTenant(siteId, tenantId);
  return authedJson(BASE, "/api/v1/notification-rules", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ siteId, incidentType, channel, recipients }),
  });
}
