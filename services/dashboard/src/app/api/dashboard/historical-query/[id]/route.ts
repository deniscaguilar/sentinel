import { NextResponse } from "next/server";
import type { NextRequest } from "next/server";

import { getHistoricalQueryResult } from "@/lib/api/analytics";
import { SessionExpiredError } from "@/lib/api/http";

export async function GET(
  _request: NextRequest,
  { params }: { params: Promise<{ id: string }> },
): Promise<NextResponse> {
  const { id } = await params;
  try {
    const result = await getHistoricalQueryResult(id);
    return NextResponse.json(result);
  } catch (error) {
    if (error instanceof SessionExpiredError) {
      return NextResponse.json({ error: "unauthenticated" }, { status: 401 });
    }
    return NextResponse.json({ error: "não foi possível consultar o status" }, { status: 502 });
  }
}
