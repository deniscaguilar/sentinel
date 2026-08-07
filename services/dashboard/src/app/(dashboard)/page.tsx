import Link from "next/link";

import { getSummary, listRecentIncidents } from "@/lib/api/analytics";
import { listCamerasBySite } from "@/lib/api/cameras";
import { isoDaysAgo, nowIso } from "@/lib/dates";
import { getPageContext } from "@/lib/page-context";

const STATUS_COLOR: Record<string, string> = {
  ATIVA: "bg-emerald-100 text-emerald-800",
  INATIVA: "bg-zinc-200 text-zinc-600",
  MANUTENCAO: "bg-amber-100 text-amber-800",
};

export default async function OverviewPage({
  searchParams,
}: {
  searchParams: Promise<{ site?: string }>;
}) {
  const { session, sites, siteId } = await getPageContext(await searchParams);

  if (!siteId) {
    return <NoSitesMessage />;
  }

  const from = isoDaysAgo(30);
  const to = nowIso();

  const [summary, cameras, recentIncidents] = await Promise.all([
    getSummary(siteId, session.tenantId, from, to),
    listCamerasBySite(siteId),
    listRecentIncidents(siteId, session.tenantId, 100),
  ]);

  const incidentsByCameraId = new Map<string, number>();
  for (const incident of recentIncidents) {
    incidentsByCameraId.set(incident.cameraId, (incidentsByCameraId.get(incident.cameraId) ?? 0) + 1);
  }

  return (
    <div className="flex flex-col gap-8">
      <section>
        <h1 className="mb-4 text-lg font-semibold">Indicadores dos últimos 30 dias</h1>
        <div className="grid grid-cols-2 gap-4 sm:grid-cols-4">
          <SummaryCard label="Incidentes" value={summary.totalIncidents} />
          <SummaryCard label="Alertas" value={summary.totalAlerts} />
          {Object.entries(summary.incidentsByStatus).map(([status, count]) => (
            <SummaryCard key={status} label={`Incidentes ${status.toLowerCase()}`} value={count} />
          ))}
        </div>
      </section>

      <section>
        <h2 className="mb-4 text-lg font-semibold">Câmeras — {sites.find((s) => s.id === siteId)?.name}</h2>
        {cameras.content.length === 0 ? (
          <p className="text-sm text-zinc-500">
            Nenhuma câmera cadastrada neste site ainda. Vá em{" "}
            <Link href="/admin/sites" className="underline">
              Administração
            </Link>
            .
          </p>
        ) : (
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {cameras.content.map((camera) => (
              <Link
                key={camera.id}
                href={`/cameras/${camera.id}?site=${siteId}`}
                className="rounded-lg border border-zinc-200 bg-white p-4 hover:border-zinc-400"
              >
                <div className="mb-2 flex items-center justify-between">
                  <span className="font-medium">{camera.model}</span>
                  <span className={`rounded-full px-2 py-0.5 text-xs font-medium ${STATUS_COLOR[camera.status]}`}>
                    {camera.status}
                  </span>
                </div>
                <p className="text-xs text-zinc-500">{camera.rtspUrl}</p>
                <p className="mt-2 text-sm text-zinc-600">
                  {incidentsByCameraId.get(camera.id) ?? 0} incidente(s) recente(s)
                </p>
              </Link>
            ))}
          </div>
        )}
      </section>
    </div>
  );
}

function SummaryCard({ label, value }: { label: string; value: number }) {
  return (
    <div className="rounded-lg border border-zinc-200 bg-white p-4">
      <p className="text-2xl font-semibold">{value}</p>
      <p className="text-sm capitalize text-zinc-500">{label}</p>
    </div>
  );
}

export function NoSitesMessage() {
  return (
    <p className="text-sm text-zinc-500">
      Nenhum site cadastrado para o seu tenant ainda. Vá em{" "}
      <Link href="/admin/sites" className="underline">
        Administração
      </Link>{" "}
      para criar o primeiro.
    </p>
  );
}
