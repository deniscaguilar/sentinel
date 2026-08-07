import { CAMERA_MANAGEMENT_SERVICE_URL } from "@/lib/api/config";
import { authedJson } from "@/lib/api/http";
import type { PagedResponse } from "@/lib/api/types";

export type SiteStatus = "ATIVO" | "INATIVO";
export type CameraStatus = "ATIVA" | "INATIVA" | "MANUTENCAO";

export interface SiteResponse {
  id: string;
  name: string;
  address: string | null;
  status: SiteStatus;
  createdAt: string;
  tenantId: string;
}

export interface CameraResponse {
  id: string;
  siteId: string;
  model: string;
  rtspUrl: string;
  status: CameraStatus;
  zones: string;
  createdAt: string;
  tenantId: string;
}

export interface GatewayResponse {
  id: string;
  siteId: string;
  modelVersion: string;
  lastSeenAt: string | null;
  cameraIds: string[];
  tenantId: string;
}

export interface CameraStatusChangeResponse {
  id: string;
  cameraId: string;
  previousStatus: CameraStatus | null;
  newStatus: CameraStatus;
  changedAt: string;
}

const BASE = CAMERA_MANAGEMENT_SERVICE_URL;

/** GET /api/v1/sites não é escopado por tenant no backend — filtra aqui (ver tenant-guard.ts). */
export async function listAllSites(page = 0, size = 100): Promise<PagedResponse<SiteResponse>> {
  return authedJson(BASE, `/api/v1/sites?page=${page}&size=${size}`);
}

export async function getSite(siteId: string): Promise<SiteResponse> {
  return authedJson(BASE, `/api/v1/sites/${siteId}`);
}

export async function createSite(name: string, address: string | null): Promise<SiteResponse> {
  return authedJson(BASE, "/api/v1/sites", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ name, address }),
  });
}

export async function updateSite(
  siteId: string,
  name: string,
  address: string | null,
  status: SiteStatus,
): Promise<SiteResponse> {
  return authedJson(BASE, `/api/v1/sites/${siteId}`, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ name, address, status }),
  });
}

export async function listCamerasBySite(siteId: string, page = 0, size = 50): Promise<PagedResponse<CameraResponse>> {
  return authedJson(BASE, `/api/v1/sites/${siteId}/cameras?page=${page}&size=${size}`);
}

export async function getCamera(cameraId: string): Promise<CameraResponse> {
  return authedJson(BASE, `/api/v1/cameras/${cameraId}`);
}

export async function createCamera(
  siteId: string,
  model: string,
  rtspUrl: string,
  zones: string | null,
): Promise<CameraResponse> {
  return authedJson(BASE, "/api/v1/cameras", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ siteId, model, rtspUrl, zones }),
  });
}

export async function updateCameraStatus(cameraId: string, status: CameraStatus): Promise<CameraResponse> {
  return authedJson(BASE, `/api/v1/cameras/${cameraId}/status`, {
    method: "PATCH",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ status }),
  });
}

export async function listCameraStatusHistory(
  cameraId: string,
  page = 0,
  size = 20,
): Promise<PagedResponse<CameraStatusChangeResponse>> {
  return authedJson(BASE, `/api/v1/cameras/${cameraId}/status-history?page=${page}&size=${size}`);
}

export async function listAllGateways(page = 0, size = 100): Promise<PagedResponse<GatewayResponse>> {
  return authedJson(BASE, `/api/v1/gateways?page=${page}&size=${size}`);
}

export async function getGateway(gatewayId: string): Promise<GatewayResponse> {
  return authedJson(BASE, `/api/v1/gateways/${gatewayId}`);
}

export async function createGateway(
  siteId: string,
  modelVersion: string,
  cameraIds: string[],
): Promise<GatewayResponse> {
  return authedJson(BASE, "/api/v1/gateways", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ siteId, modelVersion, cameraIds }),
  });
}
