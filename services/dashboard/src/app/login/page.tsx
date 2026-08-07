import { LoginForm } from "@/app/login/login-form";

export default function LoginPage() {
  return (
    <div className="flex flex-1 items-center justify-center px-4">
      <div className="w-full max-w-sm rounded-lg border border-zinc-200 bg-white p-8 shadow-sm">
        <h1 className="mb-1 text-lg font-semibold text-zinc-900">Sentinel</h1>
        <p className="mb-6 text-sm text-zinc-500">Entre com sua conta para acessar o painel.</p>
        <LoginForm />
      </div>
    </div>
  );
}
