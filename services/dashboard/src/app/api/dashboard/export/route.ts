import { NextResponse } from "next/server";
import type { NextRequest } from "next/server";

import { exportIncidentsCsv } from "@/lib/api/analytics";
import { SessionExpiredError } from "@/lib/api/http";
import { requireSession } from "@/lib/session";

export async function GET(request: NextRequest): Promise<NextResponse> {
  const session = await requireSession();
  const siteId = request.nextUrl.searchParams.get("site_id");
  const fromDate = request.nextUrl.searchParams.get("from");
  const toDate = request.nextUrl.searchParams.get("to");
  if (!siteId || !fromDate || !toDate) {
    return NextResponse.json({ error: "site_id, from e to são obrigatórios" }, { status: 400 });
  }
  // Inputs de formulário são <input type="date"> (YYYY-MM-DD, sem JS) — convertidos aqui
  // para Instant ISO-8601 completo, formato que o analytics-api-service espera.
  const from = `${fromDate}T00:00:00Z`;
  const to = `${toDate}T23:59:59Z`;

  try {
    const csv = await exportIncidentsCsv(siteId, session.tenantId, from, to);
    return new NextResponse(csv, {
      headers: {
        "Content-Type": "text/csv; charset=utf-8",
        "Content-Disposition": "attachment; filename=\"incidents.csv\"",
      },
    });
  } catch (error) {
    if (error instanceof SessionExpiredError) {
      return NextResponse.json({ error: "unauthenticated" }, { status: 401 });
    }
    return NextResponse.json({ error: "não foi possível exportar" }, { status: 502 });
  }
}
