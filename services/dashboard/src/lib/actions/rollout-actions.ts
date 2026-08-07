"use server";

import { revalidatePath } from "next/cache";

import { createModelRollout } from "@/lib/api/fleet";

export async function createModelRolloutAction(formData: FormData): Promise<void> {
  const targetModelVersion = String(formData.get("targetModelVersion") ?? "");
  const gatewayIds = formData.getAll("gatewayIds").map(String);
  await createModelRollout(targetModelVersion, gatewayIds);
  revalidatePath("/fleet");
}
