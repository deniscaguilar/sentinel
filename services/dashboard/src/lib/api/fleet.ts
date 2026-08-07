import { DEVICE_FLEET_SERVICE_URL } from "@/lib/api/config";
import { authedJson } from "@/lib/api/http";
import { assertGatewayBelongsToTenant, assertSiteBelongsToTenant } from "@/lib/api/tenant-guard";

export interface FleetStatusResponse {
  online: number;
  delayed: number;
  offline: number;
  total: number;
}

export interface HeartbeatResponse {
  cpuPct: number;
  gpuPct: number;
  fps: number;
  camerasConnected: number;
  receivedAt: string;
}

export interface GatewayTelemetryResponse {
  gatewayId: string;
  siteId: string;
  modelVersion: string;
  status: string;
  lastHeartbeatAt: string | null;
  recentHeartbeats: HeartbeatResponse[];
}

export interface RolloutTargetResponse {
  gatewayId: string;
  status: string;
  sentAt: string | null;
  confirmedAt: string | null;
  failureReason: string | null;
}

export interface ModelRolloutResponse {
  id: string;
  targetModelVersion: string;
  status: string;
  createdAt: string;
  targets: RolloutTargetResponse[];
}

const BASE = DEVICE_FLEET_SERVICE_URL;

export async function getFleetStatus(siteId: string, tenantId: string): Promise<FleetStatusResponse> {
  await assertSiteBelongsToTenant(siteId, tenantId);
  return authedJson(BASE, `/api/v1/fleet/status?site_id=${siteId}`);
}

export async function getGatewayTelemetry(gatewayId: string, tenantId: string): Promise<GatewayTelemetryResponse> {
  await assertGatewayBelongsToTenant(gatewayId, tenantId);
  return authedJson(BASE, `/api/v1/fleet/gateways/${gatewayId}/telemetry`);
}

export async function createModelRollout(
  targetModelVersion: string,
  gatewayIds: string[],
): Promise<ModelRolloutResponse> {
  return authedJson(BASE, "/api/v1/fleet/rollouts", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ targetModelVersion, gatewayIds }),
  });
}

export async function getModelRollout(rolloutId: string): Promise<ModelRolloutResponse> {
  return authedJson(BASE, `/api/v1/fleet/rollouts/${rolloutId}`);
}
