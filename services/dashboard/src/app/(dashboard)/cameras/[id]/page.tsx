import { notFound } from "next/navigation";

import { getPeopleFlow, listRecentIncidents } from "@/lib/api/analytics";
import { getCamera, listCameraStatusHistory } from "@/lib/api/cameras";
import { formatDateTime, isoDaysAgo, nowIso } from "@/lib/dates";
import { requireSession } from "@/lib/session";

export default async function CameraDetailPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const session = await requireSession();

  const camera = await getCamera(id);
  if (camera.tenantId !== session.tenantId) {
    notFound();
  }

  const from = isoDaysAgo(7);
  const to = nowIso();

  const [statusHistory, peopleFlow, incidents] = await Promise.all([
    listCameraStatusHistory(id),
    getPeopleFlow(camera.siteId, session.tenantId, from, to, id),
    listRecentIncidents(camera.siteId, session.tenantId, 100),
  ]);

  const cameraIncidents = incidents.filter((incident) => incident.cameraId === id);
  const maxCount = Math.max(1, ...peopleFlow.map((point) => point.count));

  return (
    <div className="flex flex-col gap-8">
      <section>
        <h1 className="text-lg font-semibold">{camera.model}</h1>
        <dl className="mt-2 grid grid-cols-2 gap-x-6 gap-y-1 text-sm text-zinc-600 sm:grid-cols-4">
          <div>
            <dt className="text-zinc-400">Status</dt>
            <dd>{camera.status}</dd>
          </div>
          <div>
            <dt className="text-zinc-400">RTSP</dt>
            <dd className="truncate">{camera.rtspUrl}</dd>
          </div>
          <div>
            <dt className="text-zinc-400">Cadastrada em</dt>
            <dd>{formatDateTime(camera.createdAt)}</dd>
          </div>
        </dl>
      </section>

      <section>
        <h2 className="mb-3 text-base font-semibold">Fluxo de pessoas (7 dias)</h2>
        {peopleFlow.length === 0 ? (
          <p className="text-sm text-zinc-500">Sem dados no período.</p>
        ) : (
          <div className="flex h-32 items-end gap-1 rounded-lg border border-zinc-200 bg-white p-4">
            {peopleFlow.map((point, index) => (
              <div
                key={`${point.timestamp}-${index}`}
                title={`${formatDateTime(point.timestamp)}: ${point.count}`}
                className="w-2 flex-1 rounded-t bg-zinc-700"
                style={{ height: `${Math.max(4, (point.count / maxCount) * 100)}%` }}
              />
            ))}
          </div>
        )}
      </section>

      <section>
        <h2 className="mb-3 text-base font-semibold">Histórico de status</h2>
        <table className="w-full text-left text-sm">
          <thead className="text-zinc-400">
            <tr>
              <th className="py-1 font-normal">De</th>
              <th className="py-1 font-normal">Para</th>
              <th className="py-1 font-normal">Quando</th>
            </tr>
          </thead>
          <tbody>
            {statusHistory.content.map((change) => (
              <tr key={change.id} className="border-t border-zinc-100">
                <td className="py-1.5">{change.previousStatus ?? "—"}</td>
                <td className="py-1.5">{change.newStatus}</td>
                <td className="py-1.5 text-zinc-500">{formatDateTime(change.changedAt)}</td>
              </tr>
            ))}
          </tbody>
        </table>
        {statusHistory.content.length === 0 ? <p className="text-sm text-zinc-500">Sem mudanças registradas.</p> : null}
      </section>

      <section>
        <h2 className="mb-3 text-base font-semibold">Incidentes desta câmera</h2>
        <ul className="flex flex-col gap-2">
          {cameraIncidents.map((incident) => (
            <li key={incident.id} className="rounded-lg border border-zinc-200 bg-white p-3 text-sm">
              <div className="flex items-center justify-between">
                <span className="font-medium">{incident.incidentType}</span>
                <span className="text-zinc-500">{formatDateTime(incident.lastEventAt)}</span>
              </div>
              {incident.mediaViewUrl ? (
                <a href={incident.mediaViewUrl} target="_blank" rel="noreferrer" className="text-xs text-blue-600 underline">
                  Ver mídia
                </a>
              ) : null}
            </li>
          ))}
        </ul>
        {cameraIncidents.length === 0 ? <p className="text-sm text-zinc-500">Nenhum incidente recente.</p> : null}
      </section>
    </div>
  );
}
