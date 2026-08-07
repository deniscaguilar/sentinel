import { searchAuditLog } from "@/lib/api/audit";
import { formatDateTime } from "@/lib/dates";
import { requireSession } from "@/lib/session";

export default async function AdminAuditPage({
  searchParams,
}: {
  searchParams: Promise<{ actor?: string; action?: string; page?: string }>;
}) {
  const session = await requireSession();
  if (session.role !== "ADMIN") {
    return <p className="text-sm text-zinc-500">Acesso restrito a administradores.</p>;
  }

  const params = await searchParams;
  const page = Number(params.page ?? 0);
  const result = await searchAuditLog({ actor: params.actor, action: params.action, page });

  return (
    <div className="flex flex-col gap-4">
      <h1 className="text-lg font-semibold">Trilha de auditoria</h1>

      <form method="get" className="flex flex-wrap items-end gap-3 text-sm">
        <div className="flex flex-col gap-1">
          <label htmlFor="actor">Ator (user id)</label>
          <input id="actor" name="actor" defaultValue={params.actor ?? ""} className="rounded-md border border-zinc-300 px-2 py-1" />
        </div>
        <div className="flex flex-col gap-1">
          <label htmlFor="action">Ação</label>
          <input id="action" name="action" defaultValue={params.action ?? ""} className="rounded-md border border-zinc-300 px-2 py-1" />
        </div>
        <button type="submit" className="rounded-md bg-zinc-900 px-3 py-1.5 text-white">
          Buscar
        </button>
      </form>

      <table className="w-full text-left text-sm">
        <thead className="text-zinc-400">
          <tr>
            <th className="py-1 font-normal">Quando</th>
            <th className="py-1 font-normal">Ator</th>
            <th className="py-1 font-normal">Ação</th>
            <th className="py-1 font-normal">Recurso</th>
            <th className="py-1 font-normal">Detalhes</th>
          </tr>
        </thead>
        <tbody>
          {result.content.map((entry) => (
            <tr key={entry.id} className="border-t border-zinc-100 align-top">
              <td className="py-1.5 whitespace-nowrap">{formatDateTime(entry.occurredAt)}</td>
              <td className="py-1.5 font-mono text-xs">{entry.actorUserId}</td>
              <td className="py-1.5">{entry.action}</td>
              <td className="py-1.5">
                {entry.resourceType}/{entry.resourceId}
              </td>
              <td className="py-1.5 text-xs text-zinc-500">{entry.details}</td>
            </tr>
          ))}
        </tbody>
      </table>
      {result.content.length === 0 ? <p className="text-sm text-zinc-500">Nenhum registro encontrado.</p> : null}

      <div className="flex gap-2 text-sm">
        {page > 0 ? (
          <a href={`?page=${page - 1}`} className="underline">
            Anterior
          </a>
        ) : null}
        {page + 1 < result.totalPages ? (
          <a href={`?page=${page + 1}`} className="underline">
            Próxima
          </a>
        ) : null}
      </div>
    </div>
  );
}
