import { acknowledgeAlertAction } from "@/lib/actions/alert-actions";
import { listAlerts } from "@/lib/api/alerts";
import { formatDateTime } from "@/lib/dates";
import { getPageContext } from "@/lib/page-context";
import { NoSitesMessage } from "@/app/(dashboard)/page";

const CAN_ACKNOWLEDGE = ["ADMIN", "OPERADOR"];

export default async function AlertsPage({
  searchParams,
}: {
  searchParams: Promise<{ site?: string; status?: string; page?: string }>;
}) {
  const params = await searchParams;
  const { session, siteId } = await getPageContext(params);

  if (!siteId) {
    return <NoSitesMessage />;
  }

  const page = Number(params.page ?? 0);
  const result = await listAlerts(siteId, session.tenantId, { status: params.status, page });
  const canAcknowledge = CAN_ACKNOWLEDGE.includes(session.role);

  return (
    <div className="flex flex-col gap-4">
      <h1 className="text-lg font-semibold">Alertas</h1>

      <form method="get" className="flex flex-wrap items-end gap-3 text-sm">
        <input type="hidden" name="site" value={siteId} />
        <div className="flex flex-col gap-1">
          <label htmlFor="status">Status</label>
          <select id="status" name="status" defaultValue={params.status ?? ""} className="rounded-md border border-zinc-300 px-2 py-1">
            <option value="">Todos</option>
            <option value="SENT">SENT</option>
            <option value="ACKNOWLEDGED">ACKNOWLEDGED</option>
            <option value="FAILED">FAILED</option>
          </select>
        </div>
        <button type="submit" className="rounded-md bg-zinc-900 px-3 py-1.5 text-white">
          Filtrar
        </button>
      </form>

      <ul className="flex flex-col gap-2">
        {result.content.map((alert) => (
          <li key={alert.id} className="flex items-center justify-between rounded-lg border border-zinc-200 bg-white p-3 text-sm">
            <div>
              <p className="font-medium">
                {alert.channel} → {alert.recipient}
              </p>
              <p className="text-xs text-zinc-500">
                Enviado em {formatDateTime(alert.sentAt)}
                {alert.acknowledgedAt ? ` · reconhecido em ${formatDateTime(alert.acknowledgedAt)}` : ""}
              </p>
            </div>
            <div className="flex items-center gap-2">
              <span className="rounded-full bg-zinc-100 px-2 py-0.5 text-xs">{alert.status}</span>
              {canAcknowledge && !alert.acknowledgedAt ? (
                <form action={acknowledgeAlertAction.bind(null, alert.id)}>
                  <button type="submit" className="rounded-md border border-zinc-300 px-2 py-1 text-xs hover:bg-zinc-50">
                    Reconhecer
                  </button>
                </form>
              ) : null}
            </div>
          </li>
        ))}
      </ul>
      {result.content.length === 0 ? <p className="text-sm text-zinc-500">Nenhum alerta encontrado.</p> : null}

      <div className="flex gap-2 text-sm">
        {page > 0 ? (
          <a href={`?site=${siteId}&page=${page - 1}`} className="underline">
            Anterior
          </a>
        ) : null}
        {page + 1 < result.totalPages ? (
          <a href={`?site=${siteId}&page=${page + 1}`} className="underline">
            Próxima
          </a>
        ) : null}
      </div>
    </div>
  );
}
