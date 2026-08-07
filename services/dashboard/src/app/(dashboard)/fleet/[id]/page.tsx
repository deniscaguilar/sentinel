import { notFound } from "next/navigation";

import { getGatewayTelemetry } from "@/lib/api/fleet";
import { ForbiddenTenantError } from "@/lib/api/tenant-guard";
import { formatDateTime } from "@/lib/dates";
import { requireSession } from "@/lib/session";

export default async function GatewayTelemetryPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const session = await requireSession();

  const telemetry = await getGatewayTelemetry(id, session.tenantId).catch((error) => {
    if (error instanceof ForbiddenTenantError) {
      notFound();
    }
    throw error;
  });

  return (
    <div className="flex flex-col gap-6">
      <div>
        <h1 className="text-lg font-semibold">Gateway {telemetry.modelVersion}</h1>
        <p className="text-sm text-zinc-500">
          Status {telemetry.status} · último heartbeat {formatDateTime(telemetry.lastHeartbeatAt)}
        </p>
      </div>

      <table className="w-full text-left text-sm">
        <thead className="text-zinc-400">
          <tr>
            <th className="py-1 font-normal">Recebido em</th>
            <th className="py-1 font-normal">CPU %</th>
            <th className="py-1 font-normal">GPU %</th>
            <th className="py-1 font-normal">FPS</th>
            <th className="py-1 font-normal">Câmeras conectadas</th>
          </tr>
        </thead>
        <tbody>
          {telemetry.recentHeartbeats.map((heartbeat, index) => (
            <tr key={index} className="border-t border-zinc-100">
              <td className="py-1.5">{formatDateTime(heartbeat.receivedAt)}</td>
              <td className="py-1.5">{heartbeat.cpuPct}</td>
              <td className="py-1.5">{heartbeat.gpuPct}</td>
              <td className="py-1.5">{heartbeat.fps}</td>
              <td className="py-1.5">{heartbeat.camerasConnected}</td>
            </tr>
          ))}
        </tbody>
      </table>
      {telemetry.recentHeartbeats.length === 0 ? (
        <p className="text-sm text-zinc-500">Nenhum heartbeat recebido ainda.</p>
      ) : null}
    </div>
  );
}
