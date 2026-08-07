import { createCameraAction, createGatewayAction, createSiteAction, updateCameraStatusAction } from "@/lib/actions/site-actions";
import { listCamerasBySite } from "@/lib/api/cameras";
import { listSitesForTenant } from "@/lib/api/tenant-guard";
import { requireSession } from "@/lib/session";

const CAN_MANAGE = ["ADMIN", "OPERADOR"];
const CAMERA_STATUSES = ["ATIVA", "INATIVA", "MANUTENCAO"];

export default async function AdminSitesPage() {
  const session = await requireSession();
  const canManage = CAN_MANAGE.includes(session.role);
  const sites = await listSitesForTenant(session.tenantId);
  const camerasBySite = await Promise.all(sites.map((site) => listCamerasBySite(site.id)));

  return (
    <div className="flex flex-col gap-8">
      <h1 className="text-lg font-semibold">Sites, câmeras e gateways</h1>

      {canManage ? (
        <section className="rounded-lg border border-zinc-200 bg-white p-4">
          <h2 className="mb-3 text-base font-semibold">Novo site</h2>
          <form action={createSiteAction} className="flex flex-wrap items-end gap-3 text-sm">
            <div className="flex flex-col gap-1">
              <label htmlFor="name">Nome</label>
              <input id="name" name="name" required className="rounded-md border border-zinc-300 px-2 py-1" />
            </div>
            <div className="flex flex-col gap-1">
              <label htmlFor="address">Endereço</label>
              <input id="address" name="address" className="rounded-md border border-zinc-300 px-2 py-1" />
            </div>
            <button type="submit" className="rounded-md bg-zinc-900 px-3 py-1.5 text-white">
              Criar site
            </button>
          </form>
        </section>
      ) : null}

      {sites.map((site, index) => {
        const cameras = camerasBySite[index];
        return (
          <section key={site.id} className="flex flex-col gap-4 rounded-lg border border-zinc-200 bg-white p-4">
            <div className="flex items-center justify-between">
              <div>
                <h2 className="text-base font-semibold">{site.name}</h2>
                <p className="text-xs text-zinc-500">
                  {site.address ?? "sem endereço"} · {site.status}
                </p>
              </div>
            </div>

            <div>
              <h3 className="mb-2 text-sm font-semibold">Câmeras</h3>
              <ul className="flex flex-col gap-2">
                {cameras.content.map((camera) => (
                  <li key={camera.id} className="flex items-center justify-between text-sm">
                    <span>
                      {camera.model} · {camera.rtspUrl}
                    </span>
                    {canManage ? (
                      <form action={updateCameraStatusAction.bind(null, camera.id)} className="flex items-center gap-2">
                        <select name="status" defaultValue={camera.status} className="rounded-md border border-zinc-300 px-1 py-0.5 text-xs">
                          {CAMERA_STATUSES.map((status) => (
                            <option key={status} value={status}>
                              {status}
                            </option>
                          ))}
                        </select>
                        <button type="submit" className="rounded-md border border-zinc-300 px-2 py-0.5 text-xs hover:bg-zinc-50">
                          Salvar
                        </button>
                      </form>
                    ) : (
                      <span className="text-xs text-zinc-500">{camera.status}</span>
                    )}
                  </li>
                ))}
              </ul>
              {cameras.content.length === 0 ? <p className="text-xs text-zinc-500">Nenhuma câmera.</p> : null}
            </div>

            {canManage ? (
              <div className="flex flex-col gap-4 border-t border-zinc-100 pt-4 sm:flex-row">
                <form action={createCameraAction} className="flex flex-1 flex-wrap items-end gap-2 text-sm">
                  <input type="hidden" name="siteId" value={site.id} />
                  <div className="flex flex-col gap-1">
                    <label>Modelo</label>
                    <input name="model" required className="rounded-md border border-zinc-300 px-2 py-1" />
                  </div>
                  <div className="flex flex-col gap-1">
                    <label>URL RTSP</label>
                    <input name="rtspUrl" required className="rounded-md border border-zinc-300 px-2 py-1" />
                  </div>
                  <button type="submit" className="rounded-md border border-zinc-300 px-3 py-1.5 hover:bg-zinc-50">
                    Adicionar câmera
                  </button>
                </form>

                <form action={createGatewayAction} className="flex flex-1 flex-wrap items-end gap-2 text-sm">
                  <input type="hidden" name="siteId" value={site.id} />
                  <div className="flex flex-col gap-1">
                    <label>Versão do gateway</label>
                    <input name="modelVersion" required placeholder="yolox-1.2.0" className="rounded-md border border-zinc-300 px-2 py-1" />
                  </div>
                  {cameras.content.map((camera) => (
                    <label key={camera.id} className="flex items-center gap-1 text-xs">
                      <input type="checkbox" name="cameraIds" value={camera.id} />
                      {camera.model}
                    </label>
                  ))}
                  <button type="submit" className="rounded-md border border-zinc-300 px-3 py-1.5 hover:bg-zinc-50">
                    Criar gateway
                  </button>
                </form>
              </div>
            ) : null}
          </section>
        );
      })}
      {sites.length === 0 ? <p className="text-sm text-zinc-500">Nenhum site cadastrado ainda.</p> : null}
    </div>
  );
}
