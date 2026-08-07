import { NextResponse } from "next/server";

/** Health check do container — equivalente ao /actuator/health dos serviços Java, mas este não é Spring. */
export function GET(): NextResponse {
  return NextResponse.json({ status: "UP" });
}
