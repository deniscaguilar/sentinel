"use server";

import { revalidatePath } from "next/cache";

import { changeUserRole, createUser } from "@/lib/api/auth";
import type { Role } from "@/lib/session";

export async function createUserAction(formData: FormData): Promise<void> {
  const email = String(formData.get("email") ?? "");
  const password = String(formData.get("password") ?? "");
  const role = String(formData.get("role") ?? "VISUALIZADOR") as Role;
  await createUser(email, password, role);
  revalidatePath("/admin/users");
}

export async function changeUserRoleAction(userId: string, formData: FormData): Promise<void> {
  const role = String(formData.get("role") ?? "VISUALIZADOR") as Role;
  await changeUserRole(userId, role);
  revalidatePath("/admin/users");
}
