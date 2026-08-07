"use server";

import { revalidatePath } from "next/cache";

import { acknowledgeAlert } from "@/lib/api/alerts";

export async function acknowledgeAlertAction(alertId: string): Promise<void> {
  await acknowledgeAlert(alertId);
  revalidatePath("/alerts");
}
