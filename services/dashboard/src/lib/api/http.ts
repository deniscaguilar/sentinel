import { redirect } from "next/navigation";

import { clearSessionCookies, getAccessToken, getRefreshToken, setSessionCookies } from "@/lib/session";

export class BackendError extends Error {
  constructor(
    public status: number,
    public body: string,
  ) {
    super(`Backend respondeu ${status}: ${body}`);
  }
}

export class SessionExpiredError extends Error {
  constructor() {
    super("Sessão expirada — refresh falhou");
  }
}

interface AuthTokensResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresIn: number;
}

async function refreshAccessToken(): Promise<string | null> {
  const refreshToken = await getRefreshToken();
  if (!refreshToken) {
    return null;
  }

  const authServiceUrl = process.env.AUTH_SERVICE_URL ?? "http://auth-service:8080";
  const response = await fetch(`${authServiceUrl}/api/v1/auth/refresh`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ refreshToken }),
    cache: "no-store",
  });
  if (!response.ok) {
    return null;
  }

  const tokens = (await response.json()) as AuthTokensResponse;
  try {
    await setSessionCookies(tokens.accessToken, tokens.refreshToken);
  } catch {
    // authedFetch foi chamado de dentro da renderização de um Server Component —
    // não é permitido escrever cookies aqui. O proxy.ts já faz o refresh proativo
    // antes da renderização; isto é só uma rede de segurança para esta requisição.
  }
  return tokens.accessToken;
}

type OnUnauthenticated = "redirect" | "throw";

/**
 * fetch autenticado para os serviços de backend, chamado sempre server-side
 * (Server Component, Server Action ou Route Handler — nunca do browser, ver
 * specs/11-dashboard-spec.md, "Arquitetura"). Renova o access token uma vez em
 * caso de 401 antes de desistir.
 */
export async function authedFetch(
  baseUrl: string,
  path: string,
  init: RequestInit = {},
  options: { onUnauthenticated?: OnUnauthenticated } = {},
): Promise<Response> {
  const onUnauthenticated = options.onUnauthenticated ?? "redirect";
  const accessToken = await getAccessToken();
  if (!accessToken) {
    if (onUnauthenticated === "redirect") {
      redirect("/login");
    }
    throw new SessionExpiredError();
  }

  const doFetch = (token: string) =>
    fetch(`${baseUrl}${path}`, {
      ...init,
      headers: { ...init.headers, Authorization: `Bearer ${token}` },
      cache: "no-store",
    });

  let response = await doFetch(accessToken);
  if (response.status === 401) {
    const refreshed = await refreshAccessToken();
    if (!refreshed) {
      try {
        await clearSessionCookies();
      } catch {
        // idem — sem permissão de escrita durante render
      }
      if (onUnauthenticated === "redirect") {
        redirect("/login");
      }
      throw new SessionExpiredError();
    }
    response = await doFetch(refreshed);
  }
  return response;
}

export async function authedJson<T>(
  baseUrl: string,
  path: string,
  init: RequestInit = {},
  options?: { onUnauthenticated?: OnUnauthenticated },
): Promise<T> {
  const response = await authedFetch(baseUrl, path, init, options);
  if (!response.ok) {
    throw new BackendError(response.status, await response.text());
  }
  if (response.status === 204) {
    return undefined as T;
  }
  return (await response.json()) as T;
}
