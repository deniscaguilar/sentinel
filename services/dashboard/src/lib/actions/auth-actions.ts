"use server";

import { redirect } from "next/navigation";

import { InvalidCredentialsError, login, logout } from "@/lib/api/auth";
import { clearSessionCookies, getRefreshToken, setSessionCookies } from "@/lib/session";

export interface LoginFormState {
  error: string | null;
}

export async function loginAction(_prevState: LoginFormState, formData: FormData): Promise<LoginFormState> {
  const email = String(formData.get("email") ?? "");
  const password = String(formData.get("password") ?? "");

  let tokens;
  try {
    tokens = await login(email, password);
  } catch (error) {
    if (error instanceof InvalidCredentialsError) {
      return { error: "E-mail ou senha inválidos." };
    }
    return { error: "Não foi possível entrar agora. Tente novamente em instantes." };
  }

  await setSessionCookies(tokens.accessToken, tokens.refreshToken);
  redirect("/");
}

export async function logoutAction(): Promise<void> {
  const refreshToken = await getRefreshToken();
  if (refreshToken) {
    await logout(refreshToken);
  }
  await clearSessionCookies();
  redirect("/login");
}
