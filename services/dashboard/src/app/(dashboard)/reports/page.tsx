import { isoDaysAgo, nowIso } from "@/lib/dates";
import { getPageContext } from "@/lib/page-context";
import { NoSitesMessage } from "@/app/(dashboard)/page";
import { HistoricalQueryPanel } from "@/app/(dashboard)/reports/historical-query-panel";

export default async function ReportsPage({
  searchParams,
}: {
  searchParams: Promise<{ site?: string }>;
}) {
  const params = await searchParams;
  const { siteId } = await getPageContext(params);

  if (!siteId) {
    return <NoSitesMessage />;
  }

  const defaultFrom = isoDaysAgo(30);
  const defaultTo = nowIso();

  return (
    <div className="flex flex-col gap-8">
      <section>
        <h1 className="mb-4 text-lg font-semibold">Exportar incidentes (CSV)</h1>
        <form action="/api/dashboard/export" method="get" className="flex flex-wrap items-end gap-3 text-sm">
          <input type="hidden" name="site_id" value={siteId} />
          <div className="flex flex-col gap-1">
            <label htmlFor="export-from">De</label>
            <input
              id="export-from"
              type="date"
              name="from"
              defaultValue={defaultFrom.slice(0, 10)}
              className="rounded-md border border-zinc-300 px-2 py-1"
            />
          </div>
          <div className="flex flex-col gap-1">
            <label htmlFor="export-to">Até</label>
            <input
              id="export-to"
              type="date"
              name="to"
              defaultValue={defaultTo.slice(0, 10)}
              className="rounded-md border border-zinc-300 px-2 py-1"
            />
          </div>
          <button type="submit" className="rounded-md bg-zinc-900 px-3 py-1.5 text-white">
            Baixar CSV
          </button>
        </form>
      </section>

      <section>
        <h2 className="mb-4 text-lg font-semibold">Consulta histórica (dados fora da retenção quente)</h2>
        <HistoricalQueryPanel siteId={siteId} />
      </section>
    </div>
  );
}
