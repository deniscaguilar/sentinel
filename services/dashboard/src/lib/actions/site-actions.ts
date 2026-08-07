"use server";

import { revalidatePath } from "next/cache";

import { createCamera, createGateway, createSite, updateCameraStatus, updateSite } from "@/lib/api/cameras";
import type { CameraStatus, SiteStatus } from "@/lib/api/cameras";

export async function createSiteAction(formData: FormData): Promise<void> {
  const name = String(formData.get("name") ?? "");
  const address = String(formData.get("address") ?? "") || null;
  await createSite(name, address);
  revalidatePath("/admin/sites");
}

export async function updateSiteAction(siteId: string, formData: FormData): Promise<void> {
  const name = String(formData.get("name") ?? "");
  const address = String(formData.get("address") ?? "") || null;
  const status = String(formData.get("status") ?? "ATIVO") as SiteStatus;
  await updateSite(siteId, name, address, status);
  revalidatePath("/admin/sites");
}

export async function createCameraAction(formData: FormData): Promise<void> {
  const siteId = String(formData.get("siteId") ?? "");
  const model = String(formData.get("model") ?? "");
  const rtspUrl = String(formData.get("rtspUrl") ?? "");
  await createCamera(siteId, model, rtspUrl, null);
  revalidatePath("/admin/sites");
}

export async function updateCameraStatusAction(cameraId: string, formData: FormData): Promise<void> {
  const status = String(formData.get("status") ?? "ATIVA") as CameraStatus;
  await updateCameraStatus(cameraId, status);
  revalidatePath(`/cameras/${cameraId}`);
  revalidatePath("/admin/sites");
}

export async function createGatewayAction(formData: FormData): Promise<void> {
  const siteId = String(formData.get("siteId") ?? "");
  const modelVersion = String(formData.get("modelVersion") ?? "");
  const cameraIds = formData.getAll("cameraIds").map(String);
  await createGateway(siteId, modelVersion, cameraIds);
  revalidatePath("/admin/sites");
}
