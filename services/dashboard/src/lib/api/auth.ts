import { AUTH_SERVICE_URL } from "@/lib/api/config";
import { authedJson } from "@/lib/api/http";
import type { PagedResponse } from "@/lib/api/types";
import type { Role } from "@/lib/session";

export interface AuthTokens {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresIn: number;
}

export interface UserResponse {
  id: string;
  email: string;
  role: Role;
  active: boolean;
  createdAt: string;
  tenantId: string;
}

export class InvalidCredentialsError extends Error {}

export async function login(email: string, password: string): Promise<AuthTokens> {
  const response = await fetch(`${AUTH_SERVICE_URL}/api/v1/auth/login`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ email, password }),
    cache: "no-store",
  });
  if (response.status === 401) {
    throw new InvalidCredentialsError();
  }
  if (!response.ok) {
    throw new Error(`login falhou: ${response.status}`);
  }
  return (await response.json()) as AuthTokens;
}

export async function logout(refreshToken: string): Promise<void> {
  await fetch(`${AUTH_SERVICE_URL}/api/v1/auth/logout`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ refreshToken }),
    cache: "no-store",
  });
}

export async function listUsers(page = 0, size = 20): Promise<PagedResponse<UserResponse>> {
  return authedJson(AUTH_SERVICE_URL, `/api/v1/users?page=${page}&size=${size}`);
}

export async function createUser(email: string, password: string, role: Role): Promise<UserResponse> {
  return authedJson(AUTH_SERVICE_URL, "/api/v1/users", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ email, password, role }),
  });
}

export async function changeUserRole(userId: string, role: Role): Promise<UserResponse> {
  return authedJson(AUTH_SERVICE_URL, `/api/v1/users/${userId}/role`, {
    method: "PATCH",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ role }),
  });
}
