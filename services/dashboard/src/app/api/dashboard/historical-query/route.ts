import { NextResponse } from "next/server";
import type { NextRequest } from "next/server";

import { startHistoricalQuery } from "@/lib/api/analytics";
import { SessionExpiredError } from "@/lib/api/http";
import { requireSession } from "@/lib/session";

export async function POST(request: NextRequest): Promise<NextResponse> {
  const session = await requireSession();
  const { siteId, from, to } = (await request.json()) as { siteId: string; from: string; to: string };
  // <input type="datetime-local"> não inclui timezone (ex.: "2026-08-01T14:30") — o
  // analytics-api-service espera um Instant ISO-8601 completo.
  const toInstant = (value: string) => (value.endsWith("Z") ? value : `${value}:00Z`);

  try {
    const result = await startHistoricalQuery(siteId, session.tenantId, toInstant(from), toInstant(to));
    return NextResponse.json(result);
  } catch (error) {
    if (error instanceof SessionExpiredError) {
      return NextResponse.json({ error: "unauthenticated" }, { status: 401 });
    }
    return NextResponse.json({ error: "não foi possível iniciar a consulta" }, { status: 502 });
  }
}
