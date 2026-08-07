import { changeUserRoleAction, createUserAction } from "@/lib/actions/user-actions";
import { listUsers } from "@/lib/api/auth";
import { formatDateTime } from "@/lib/dates";
import { requireSession } from "@/lib/session";

const ROLES = ["ADMIN", "OPERADOR", "VISUALIZADOR"];

export default async function AdminUsersPage() {
  const session = await requireSession();
  if (session.role !== "ADMIN") {
    return <p className="text-sm text-zinc-500">Acesso restrito a administradores.</p>;
  }

  const users = await listUsers();

  return (
    <div className="flex flex-col gap-8">
      <h1 className="text-lg font-semibold">Usuários</h1>

      <section className="rounded-lg border border-zinc-200 bg-white p-4">
        <h2 className="mb-3 text-base font-semibold">Novo usuário</h2>
        <form action={createUserAction} className="flex flex-wrap items-end gap-3 text-sm">
          <div className="flex flex-col gap-1">
            <label>E-mail</label>
            <input name="email" type="email" required className="rounded-md border border-zinc-300 px-2 py-1" />
          </div>
          <div className="flex flex-col gap-1">
            <label>Senha</label>
            <input name="password" type="password" required minLength={8} className="rounded-md border border-zinc-300 px-2 py-1" />
          </div>
          <div className="flex flex-col gap-1">
            <label>Role</label>
            <select name="role" defaultValue="VISUALIZADOR" className="rounded-md border border-zinc-300 px-2 py-1">
              {ROLES.map((role) => (
                <option key={role} value={role}>
                  {role}
                </option>
              ))}
            </select>
          </div>
          <button type="submit" className="rounded-md bg-zinc-900 px-3 py-1.5 text-white">
            Criar
          </button>
        </form>
      </section>

      <table className="w-full text-left text-sm">
        <thead className="text-zinc-400">
          <tr>
            <th className="py-1 font-normal">E-mail</th>
            <th className="py-1 font-normal">Role</th>
            <th className="py-1 font-normal">Ativo</th>
            <th className="py-1 font-normal">Criado em</th>
            <th className="py-1 font-normal" />
          </tr>
        </thead>
        <tbody>
          {users.content.map((user) => (
            <tr key={user.id} className="border-t border-zinc-100">
              <td className="py-1.5">{user.email}</td>
              <td className="py-1.5">{user.role}</td>
              <td className="py-1.5">{user.active ? "sim" : "não"}</td>
              <td className="py-1.5 text-zinc-500">{formatDateTime(user.createdAt)}</td>
              <td className="py-1.5">
                <form action={changeUserRoleAction.bind(null, user.id)} className="flex items-center gap-2">
                  <select name="role" defaultValue={user.role} className="rounded-md border border-zinc-300 px-1 py-0.5 text-xs">
                    {ROLES.map((role) => (
                      <option key={role} value={role}>
                        {role}
                      </option>
                    ))}
                  </select>
                  <button type="submit" className="rounded-md border border-zinc-300 px-2 py-0.5 text-xs hover:bg-zinc-50">
                    Salvar
                  </button>
                </form>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
