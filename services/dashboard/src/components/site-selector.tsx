"use client";

import { usePathname, useRouter, useSearchParams } from "next/navigation";

import type { SiteResponse } from "@/lib/api/cameras";

export function SiteSelector({ sites }: { sites: SiteResponse[] }) {
  const router = useRouter();
  const pathname = usePathname();
  const searchParams = useSearchParams();
  const currentSiteId = searchParams.get("site") ?? sites[0]?.id ?? "";

  if (sites.length === 0) {
    return <span className="text-sm text-zinc-400">Nenhum site cadastrado</span>;
  }

  return (
    <select
      value={currentSiteId}
      onChange={(event) => {
        const params = new URLSearchParams(searchParams.toString());
        params.set("site", event.target.value);
        router.push(`${pathname}?${params.toString()}`);
      }}
      className="rounded-md border border-zinc-300 bg-white px-2 py-1 text-sm"
      aria-label="Site selecionado"
    >
      {sites.map((site) => (
        <option key={site.id} value={site.id}>
          {site.name}
        </option>
      ))}
    </select>
  );
}
