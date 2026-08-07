import { AUDIT_COMPLIANCE_SERVICE_URL } from "@/lib/api/config";
import { authedJson } from "@/lib/api/http";
import type { PagedResponse } from "@/lib/api/types";

export interface AuditLogEntryResponse {
  id: number;
  actorUserId: string;
  action: string;
  resourceType: string;
  resourceId: string;
  details: string | null;
  occurredAt: string;
}

const BASE = AUDIT_COMPLIANCE_SERVICE_URL;

export async function searchAuditLog(
  options: { actor?: string; action?: string; from?: string; to?: string; page?: number; size?: number } = {},
): Promise<PagedResponse<AuditLogEntryResponse>> {
  const params = new URLSearchParams({ page: String(options.page ?? 0), size: String(options.size ?? 20) });
  if (options.actor) params.set("actor", options.actor);
  if (options.action) params.set("action", options.action);
  if (options.from) params.set("from", options.from);
  if (options.to) params.set("to", options.to);
  return authedJson(BASE, `/api/v1/audit/log?${params.toString()}`);
}
