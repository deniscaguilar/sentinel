import { NextResponse } from "next/server";
import type { NextRequest } from "next/server";

import { AUTH_SERVICE_URL } from "@/lib/api/config";
import { ACCESS_TOKEN_COOKIE, COOKIES_SECURE, decodeJwt, REFRESH_TOKEN_COOKIE } from "@/lib/session";

const REFRESH_MARGIN_SECONDS = 30;

interface AuthTokensResponse {
  accessToken: string;
  refreshToken: string;
}

function isExpiredOrExpiringSoon(accessToken: string | undefined): boolean {
  if (!accessToken) {
    return true;
  }
  try {
    const claims = decodeJwt(accessToken);
    const nowSeconds = Date.now() / 1000;
    return claims.exp - nowSeconds < REFRESH_MARGIN_SECONDS;
  } catch {
    return true;
  }
}

async function refresh(refreshToken: string): Promise<AuthTokensResponse | null> {
  try {
    const response = await fetch(`${AUTH_SERVICE_URL}/api/v1/auth/refresh`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ refreshToken }),
      cache: "no-store",
    });
    if (!response.ok) {
      return null;
    }
    return (await response.json()) as AuthTokensResponse;
  } catch {
    return null;
  }
}

const COOKIE_OPTIONS = {
  httpOnly: true,
  secure: COOKIES_SECURE,
  sameSite: "lax" as const,
  path: "/",
};

export async function proxy(request: NextRequest): Promise<NextResponse> {
  const isLoginRoute = request.nextUrl.pathname === "/login";
  const accessToken = request.cookies.get(ACCESS_TOKEN_COOKIE)?.value;
  const refreshToken = request.cookies.get(REFRESH_TOKEN_COOKIE)?.value;

  if (!refreshToken) {
    if (isLoginRoute) {
      return NextResponse.next();
    }
    return NextResponse.redirect(new URL("/login", request.url));
  }

  if (!isExpiredOrExpiringSoon(accessToken)) {
    if (isLoginRoute) {
      return NextResponse.redirect(new URL("/", request.url));
    }
    return NextResponse.next();
  }

  const refreshed = await refresh(refreshToken);
  if (!refreshed) {
    if (isLoginRoute) {
      return NextResponse.next();
    }
    const response = NextResponse.redirect(new URL("/login", request.url));
    response.cookies.delete(ACCESS_TOKEN_COOKIE);
    response.cookies.delete(REFRESH_TOKEN_COOKIE);
    return response;
  }

  const response = isLoginRoute
    ? NextResponse.redirect(new URL("/", request.url))
    : NextResponse.next();
  const newAccessClaims = decodeJwt(refreshed.accessToken);
  response.cookies.set(ACCESS_TOKEN_COOKIE, refreshed.accessToken, {
    ...COOKIE_OPTIONS,
    expires: new Date(newAccessClaims.exp * 1000),
  });
  response.cookies.set(REFRESH_TOKEN_COOKIE, refreshed.refreshToken, {
    ...COOKIE_OPTIONS,
    maxAge: 60 * 60 * 24 * 7,
  });
  return response;
}

export const config = {
  matcher: ["/((?!api/health|_next/static|_next/image|favicon.ico).*)"],
};
