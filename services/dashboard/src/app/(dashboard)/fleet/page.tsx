import Link from "next/link";

import { createModelRolloutAction } from "@/lib/actions/rollout-actions";
import { listGatewaysForTenant } from "@/lib/api/tenant-guard";
import { getFleetStatus } from "@/lib/api/fleet";
import { getPageContext } from "@/lib/page-context";
import { NoSitesMessage } from "@/app/(dashboard)/page";

const CAN_MANAGE_ROLLOUT = ["ADMIN", "OPERADOR"];

export default async function FleetPage({
  searchParams,
}: {
  searchParams: Promise<{ site?: string }>;
}) {
  const params = await searchParams;
  const { session, siteId } = await getPageContext(params);

  if (!siteId) {
    return <NoSitesMessage />;
  }

  const [status, allGateways] = await Promise.all([
    getFleetStatus(siteId, session.tenantId),
    listGatewaysForTenant(session.tenantId),
  ]);
  const gateways = allGateways.filter((g) => g.siteId === siteId);
  const canManage = CAN_MANAGE_ROLLOUT.includes(session.role);

  return (
    <div className="flex flex-col gap-8">
      <section>
        <h1 className="mb-4 text-lg font-semibold">Fleet health</h1>
        <div className="grid grid-cols-2 gap-4 sm:grid-cols-4">
          <StatusCard label="Online" value={status.online} />
          <StatusCard label="Atrasados" value={status.delayed} />
          <StatusCard label="Offline" value={status.offline} />
          <StatusCard label="Total" value={status.total} />
        </div>
      </section>

      <section>
        <h2 className="mb-3 text-base font-semibold">Gateways deste site</h2>
        <ul className="flex flex-col gap-2">
          {gateways.map((gateway) => (
            <li key={gateway.id} className="flex items-center justify-between rounded-lg border border-zinc-200 bg-white p-3 text-sm">
              <div>
                <p className="font-medium">{gateway.modelVersion}</p>
                <p className="text-xs text-zinc-500">{gateway.id}</p>
              </div>
              <Link href={`/fleet/${gateway.id}`} className="text-xs underline">
                Telemetria
              </Link>
            </li>
          ))}
        </ul>
        {gateways.length === 0 ? <p className="text-sm text-zinc-500">Nenhum gateway cadastrado neste site.</p> : null}
      </section>

      {canManage && gateways.length > 0 ? (
        <section>
          <h2 className="mb-3 text-base font-semibold">Rollout de modelo</h2>
          <form action={createModelRolloutAction} className="flex flex-wrap items-end gap-3 text-sm">
            <div className="flex flex-col gap-1">
              <label htmlFor="targetModelVersion">Versão alvo</label>
              <input
                id="targetModelVersion"
                name="targetModelVersion"
                required
                placeholder="yolox-1.3.0"
                className="rounded-md border border-zinc-300 px-2 py-1"
              />
            </div>
            <fieldset className="flex flex-col gap-1">
              <legend>Gateways</legend>
              {gateways.map((gateway) => (
                <label key={gateway.id} className="flex items-center gap-2 text-xs">
                  <input type="checkbox" name="gatewayIds" value={gateway.id} />
                  {gateway.modelVersion} ({gateway.id.slice(0, 8)})
                </label>
              ))}
            </fieldset>
            <button type="submit" className="rounded-md bg-zinc-900 px-3 py-1.5 text-white">
              Disparar rollout
            </button>
          </form>
        </section>
      ) : null}
    </div>
  );
}

function StatusCard({ label, value }: { label: string; value: number }) {
  return (
    <div className="rounded-lg border border-zinc-200 bg-white p-4">
      <p className="text-2xl font-semibold">{value}</p>
      <p className="text-sm text-zinc-500">{label}</p>
    </div>
  );
}
