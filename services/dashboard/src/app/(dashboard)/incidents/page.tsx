import Link from "next/link";

import { listIncidents } from "@/lib/api/incidents";
import { formatDateTime } from "@/lib/dates";
import { getPageContext } from "@/lib/page-context";
import { NoSitesMessage } from "@/app/(dashboard)/page";

export default async function IncidentsPage({
  searchParams,
}: {
  searchParams: Promise<{ site?: string; status?: string; camera?: string; page?: string }>;
}) {
  const params = await searchParams;
  const { session, siteId } = await getPageContext(params);

  if (!siteId) {
    return <NoSitesMessage />;
  }

  const page = Number(params.page ?? 0);
  const result = await listIncidents(siteId, session.tenantId, { status: params.status, page });
  const incidents = params.camera ? result.content.filter((i) => i.cameraId === params.camera) : result.content;

  return (
    <div className="flex flex-col gap-4">
      <h1 className="text-lg font-semibold">Incidentes</h1>

      <form method="get" className="flex flex-wrap items-end gap-3 text-sm">
        <input type="hidden" name="site" value={siteId} />
        <div className="flex flex-col gap-1">
          <label htmlFor="status">Status</label>
          <select id="status" name="status" defaultValue={params.status ?? ""} className="rounded-md border border-zinc-300 px-2 py-1">
            <option value="">Todos</option>
            <option value="OPEN">OPEN</option>
            <option value="CLOSED">CLOSED</option>
          </select>
        </div>
        <button type="submit" className="rounded-md bg-zinc-900 px-3 py-1.5 text-white">
          Filtrar
        </button>
      </form>

      <ul className="flex flex-col gap-2">
        {incidents.map((incident) => (
          <li key={incident.id}>
            <Link
              href={`/incidents/${incident.id}`}
              className="flex items-center justify-between rounded-lg border border-zinc-200 bg-white p-3 text-sm hover:border-zinc-400"
            >
              <div>
                <p className="font-medium">{incident.incidentType}</p>
                <p className="text-xs text-zinc-500">
                  {incident.eventCount} evento(s) · {formatDateTime(incident.firstEventAt)} → {formatDateTime(incident.lastEventAt)}
                </p>
              </div>
              <span className="rounded-full bg-zinc-100 px-2 py-0.5 text-xs">{incident.status}</span>
            </Link>
          </li>
        ))}
      </ul>
      {incidents.length === 0 ? <p className="text-sm text-zinc-500">Nenhum incidente encontrado.</p> : null}

      <div className="flex gap-2 text-sm">
        {page > 0 ? (
          <Link href={`?site=${siteId}&page=${page - 1}`} className="underline">
            Anterior
          </Link>
        ) : null}
        {page + 1 < result.totalPages ? (
          <Link href={`?site=${siteId}&page=${page + 1}`} className="underline">
            Próxima
          </Link>
        ) : null}
      </div>
    </div>
  );
}
