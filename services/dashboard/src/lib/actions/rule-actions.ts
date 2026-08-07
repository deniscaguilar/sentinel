"use server";

import { revalidatePath } from "next/cache";

import { updateRuleConfig } from "@/lib/api/incidents";
import { createNotificationRule } from "@/lib/api/alerts";
import { requireSession } from "@/lib/session";

export async function updateRuleConfigAction(eventType: string, formData: FormData): Promise<void> {
  const dedupWindowSeconds = Number(formData.get("dedupWindowSeconds") ?? 0);
  const minEventCount = Number(formData.get("minEventCount") ?? 1);
  const metadataField = String(formData.get("metadataField") ?? "") || null;
  const metadataMinValueRaw = String(formData.get("metadataMinValue") ?? "");
  const metadataMinValue = metadataMinValueRaw ? Number(metadataMinValueRaw) : null;

  await updateRuleConfig(eventType, dedupWindowSeconds, minEventCount, metadataField, metadataMinValue);
  revalidatePath("/admin/rules");
}

export async function createNotificationRuleAction(formData: FormData): Promise<void> {
  const session = await requireSession();
  const siteId = String(formData.get("siteId") ?? "");
  const incidentType = String(formData.get("incidentType") ?? "");
  const channel = String(formData.get("channel") ?? "email");
  const recipients = String(formData.get("recipients") ?? "")
    .split(",")
    .map((r) => r.trim())
    .filter(Boolean);

  await createNotificationRule(siteId, session.tenantId, incidentType, channel, recipients);
  revalidatePath("/admin/rules");
}
