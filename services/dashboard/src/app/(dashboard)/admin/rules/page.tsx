import { createNotificationRuleAction, updateRuleConfigAction } from "@/lib/actions/rule-actions";
import { listNotificationRules } from "@/lib/api/alerts";
import { listRuleConfigs } from "@/lib/api/incidents";
import { getPageContext } from "@/lib/page-context";
import { NoSitesMessage } from "@/app/(dashboard)/page";

const CAN_MANAGE = ["ADMIN", "OPERADOR"];

export default async function AdminRulesPage({
  searchParams,
}: {
  searchParams: Promise<{ site?: string }>;
}) {
  const params = await searchParams;
  const { session, siteId } = await getPageContext(params);

  if (!siteId) {
    return <NoSitesMessage />;
  }

  const canManage = CAN_MANAGE.includes(session.role);
  const [ruleConfigs, notificationRules] = await Promise.all([
    listRuleConfigs(),
    listNotificationRules(siteId, session.tenantId),
  ]);

  return (
    <div className="flex flex-col gap-8">
      <section>
        <h1 className="mb-4 text-lg font-semibold">Regras de correlação</h1>
        <div className="flex flex-col gap-3">
          {ruleConfigs.map((rule) => (
            <form
              key={rule.eventType}
              action={updateRuleConfigAction.bind(null, rule.eventType)}
              className="flex flex-wrap items-end gap-3 rounded-lg border border-zinc-200 bg-white p-3 text-sm"
            >
              <span className="w-48 font-medium">{rule.eventType}</span>
              <div className="flex flex-col gap-1">
                <label>Janela de dedup (s)</label>
                <input
                  name="dedupWindowSeconds"
                  type="number"
                  min={1}
                  defaultValue={rule.dedupWindowSeconds}
                  disabled={!canManage}
                  className="w-24 rounded-md border border-zinc-300 px-2 py-1"
                />
              </div>
              <div className="flex flex-col gap-1">
                <label>Contagem mínima</label>
                <input
                  name="minEventCount"
                  type="number"
                  min={1}
                  defaultValue={rule.minEventCount}
                  disabled={!canManage}
                  className="w-24 rounded-md border border-zinc-300 px-2 py-1"
                />
              </div>
              <div className="flex flex-col gap-1">
                <label>Campo de metadata</label>
                <input
                  name="metadataField"
                  defaultValue={rule.metadataField ?? ""}
                  disabled={!canManage}
                  className="w-40 rounded-md border border-zinc-300 px-2 py-1"
                />
              </div>
              <div className="flex flex-col gap-1">
                <label>Valor mínimo</label>
                <input
                  name="metadataMinValue"
                  type="number"
                  defaultValue={rule.metadataMinValue ?? ""}
                  disabled={!canManage}
                  className="w-24 rounded-md border border-zinc-300 px-2 py-1"
                />
              </div>
              {canManage ? (
                <button type="submit" className="rounded-md bg-zinc-900 px-3 py-1.5 text-white">
                  Salvar
                </button>
              ) : null}
            </form>
          ))}
        </div>
      </section>

      <section>
        <h2 className="mb-4 text-lg font-semibold">Destinatários de notificação</h2>
        <ul className="mb-4 flex flex-col gap-2">
          {notificationRules.map((rule) => (
            <li key={rule.id} className="rounded-lg border border-zinc-200 bg-white p-3 text-sm">
              <span className="font-medium">{rule.incidentType}</span> · {rule.channel} · {rule.recipients.join(", ")}
            </li>
          ))}
        </ul>
        {notificationRules.length === 0 ? <p className="text-sm text-zinc-500">Nenhum destinatário cadastrado.</p> : null}

        {canManage ? (
          <form action={createNotificationRuleAction} className="flex flex-wrap items-end gap-3 text-sm">
            <input type="hidden" name="siteId" value={siteId} />
            <div className="flex flex-col gap-1">
              <label>Tipo de incidente</label>
              <input name="incidentType" required placeholder="object.abandoned" className="rounded-md border border-zinc-300 px-2 py-1" />
            </div>
            <div className="flex flex-col gap-1">
              <label>Canal</label>
              <select name="channel" defaultValue="email" className="rounded-md border border-zinc-300 px-2 py-1">
                <option value="email">email</option>
                <option value="webhook">webhook</option>
                <option value="sms">sms</option>
              </select>
            </div>
            <div className="flex flex-col gap-1">
              <label>Destinatários (separados por vírgula)</label>
              <input name="recipients" required placeholder="ops@exemplo.com" className="w-64 rounded-md border border-zinc-300 px-2 py-1" />
            </div>
            <button type="submit" className="rounded-md bg-zinc-900 px-3 py-1.5 text-white">
              Adicionar
            </button>
          </form>
        ) : null}
      </section>
    </div>
  );
}
