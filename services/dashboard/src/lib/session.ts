import { cookies } from "next/headers";

export const ACCESS_TOKEN_COOKIE = "sentinel_at";
export const REFRESH_TOKEN_COOKIE = "sentinel_rt";

export type Role = "ADMIN" | "OPERADOR" | "VISUALIZADOR";

export interface SessionClaims {
  userId: string;
  email: string;
  role: Role;
  tenantId: string;
  expiresAt: number;
}

interface RawJwtClaims {
  sub: string;
  email: string;
  role: Role;
  tenant_id: string;
  exp: number;
}

/**
 * Decodifica (sem verificar assinatura) o payload de um JWT. Seguro aqui porque o
 * dashboard nunca aceita um token de fora — só lê tokens que ele mesmo gravou no
 * cookie logo após uma resposta bem-sucedida de login/refresh do auth-service
 * (specs/11-dashboard-spec.md, "Sessão e autenticação").
 */
export function decodeJwt(token: string): RawJwtClaims {
  const payload = token.split(".")[1];
  const base64 = payload.replace(/-/g, "+").replace(/_/g, "/");
  const json = Buffer.from(base64, "base64").toString("utf8");
  return JSON.parse(json) as RawJwtClaims;
}

function toSessionClaims(raw: RawJwtClaims): SessionClaims {
  return {
    userId: raw.sub,
    email: raw.email,
    role: raw.role,
    tenantId: raw.tenant_id,
    expiresAt: raw.exp,
  };
}

/** Lê a sessão atual a partir do cookie httpOnly. Nulo se não houver access token (usuário deslogado). */
export async function getSession(): Promise<SessionClaims | null> {
  const cookieStore = await cookies();
  const accessToken = cookieStore.get(ACCESS_TOKEN_COOKIE)?.value;
  if (!accessToken) {
    return null;
  }
  return toSessionClaims(decodeJwt(accessToken));
}

/** Usado por Server Components/Actions que exigem sessão válida — o proxy já garante isso antes de chegar aqui. */
export async function requireSession(): Promise<SessionClaims> {
  const session = await getSession();
  if (!session) {
    throw new Error("Sessão ausente — rota deveria estar protegida pelo proxy.ts");
  }
  return session;
}

export async function getAccessToken(): Promise<string | null> {
  const cookieStore = await cookies();
  return cookieStore.get(ACCESS_TOKEN_COOKIE)?.value ?? null;
}

export async function getRefreshToken(): Promise<string | null> {
  const cookieStore = await cookies();
  return cookieStore.get(REFRESH_TOKEN_COOKIE)?.value ?? null;
}

// RNF02 (specs/11-dashboard-spec.md): Secure é obrigatório em produção (exige HTTPS
// no ALB). COOKIE_SECURE=false só existe para testar localmente via HTTP puro
// (docker-compose sem TLS) — nunca setado fora desse cenário.
export const COOKIES_SECURE = process.env.COOKIE_SECURE !== "false";

const COOKIE_BASE = {
  httpOnly: true,
  secure: COOKIES_SECURE,
  sameSite: "lax" as const,
  path: "/",
};

/** Só pode ser chamado de um Server Action ou Route Handler (nunca durante a renderização de um Server Component). */
export async function setSessionCookies(accessToken: string, refreshToken: string): Promise<void> {
  const cookieStore = await cookies();
  const accessClaims = decodeJwt(accessToken);
  cookieStore.set(ACCESS_TOKEN_COOKIE, accessToken, {
    ...COOKIE_BASE,
    expires: new Date(accessClaims.exp * 1000),
  });
  // Refresh token não carrega exp legível pelo dashboard (é opaco, ver auth-service) — vida longa fixa.
  cookieStore.set(REFRESH_TOKEN_COOKIE, refreshToken, {
    ...COOKIE_BASE,
    maxAge: 60 * 60 * 24 * 7,
  });
}

/** Idem — só em Server Action ou Route Handler. */
export async function clearSessionCookies(): Promise<void> {
  const cookieStore = await cookies();
  cookieStore.delete(ACCESS_TOKEN_COOKIE);
  cookieStore.delete(REFRESH_TOKEN_COOKIE);
}
