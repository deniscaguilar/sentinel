import { notFound } from "next/navigation";

import { getIncident } from "@/lib/api/incidents";
import { formatDateTime } from "@/lib/dates";
import { requireSession } from "@/lib/session";
import { listSitesForTenant } from "@/lib/api/tenant-guard";

export default async function IncidentDetailPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const session = await requireSession();

  const detail = await getIncident(id);
  const tenantSites = await listSitesForTenant(session.tenantId);
  if (!tenantSites.some((s) => s.id === detail.incident.siteId)) {
    notFound();
  }

  const { incident } = detail;

  return (
    <div className="flex flex-col gap-6">
      <div>
        <h1 className="text-lg font-semibold">{incident.incidentType}</h1>
        <p className="text-sm text-zinc-500">
          {formatDateTime(incident.firstEventAt)} → {formatDateTime(incident.lastEventAt)} · {incident.eventCount} evento(s)
        </p>
      </div>

      <dl className="grid grid-cols-2 gap-x-6 gap-y-2 text-sm sm:grid-cols-3">
        <div>
          <dt className="text-zinc-400">Status</dt>
          <dd>{incident.status}</dd>
        </div>
        <div>
          <dt className="text-zinc-400">Alertado em</dt>
          <dd>{formatDateTime(incident.alertedAt)}</dd>
        </div>
        <div>
          <dt className="text-zinc-400">Câmera</dt>
          <dd>{incident.cameraId}</dd>
        </div>
      </dl>

      <div>
        <h2 className="mb-2 text-base font-semibold">Eventos correlacionados</h2>
        <ul className="list-inside list-disc text-sm text-zinc-600">
          {detail.eventIds.map((eventId) => (
            <li key={eventId} className="font-mono text-xs">
              {eventId}
            </li>
          ))}
        </ul>
      </div>

      {Object.keys(incident.metadata ?? {}).length > 0 ? (
        <div>
          <h2 className="mb-2 text-base font-semibold">Metadata</h2>
          <pre className="rounded-lg border border-zinc-200 bg-white p-3 text-xs">
            {JSON.stringify(incident.metadata, null, 2)}
          </pre>
        </div>
      ) : null}
    </div>
  );
}
