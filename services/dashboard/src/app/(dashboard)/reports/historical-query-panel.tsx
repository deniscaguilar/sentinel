"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";

interface QueryResult {
  status: string;
  columns: string[];
  rows: Record<string, string>[];
  failureReason: string | null;
}

const POLL_INTERVAL_MS = 2000;
const TERMINAL_STATES = ["SUCCEEDED", "FAILED", "CANCELLED"];

export function HistoricalQueryPanel({ siteId }: { siteId: string }) {
  const router = useRouter();
  const [from, setFrom] = useState("");
  const [to, setTo] = useState("");
  const [status, setStatus] = useState<"idle" | "running" | "error">("idle");
  const [result, setResult] = useState<QueryResult | null>(null);

  async function poll(queryExecutionId: string) {
    const response = await fetch(`/api/dashboard/historical-query/${queryExecutionId}`);
    if (response.status === 401) {
      router.push("/login");
      return;
    }
    if (!response.ok) {
      setStatus("error");
      return;
    }
    const body = (await response.json()) as QueryResult;
    if (TERMINAL_STATES.includes(body.status)) {
      setResult(body);
      setStatus("idle");
    } else {
      setTimeout(() => poll(queryExecutionId), POLL_INTERVAL_MS);
    }
  }

  async function startQuery(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setStatus("running");
    setResult(null);
    const response = await fetch("/api/dashboard/historical-query", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ siteId, from, to }),
    });
    if (response.status === 401) {
      router.push("/login");
      return;
    }
    if (!response.ok) {
      setStatus("error");
      return;
    }
    const { queryExecutionId } = (await response.json()) as { queryExecutionId: string };
    poll(queryExecutionId);
  }

  return (
    <div className="flex flex-col gap-3">
      <form onSubmit={startQuery} className="flex flex-wrap items-end gap-3 text-sm">
        <div className="flex flex-col gap-1">
          <label htmlFor="hq-from">De</label>
          <input
            id="hq-from"
            type="datetime-local"
            required
            value={from}
            onChange={(e) => setFrom(e.target.value)}
            className="rounded-md border border-zinc-300 px-2 py-1"
          />
        </div>
        <div className="flex flex-col gap-1">
          <label htmlFor="hq-to">Até</label>
          <input
            id="hq-to"
            type="datetime-local"
            required
            value={to}
            onChange={(e) => setTo(e.target.value)}
            className="rounded-md border border-zinc-300 px-2 py-1"
          />
        </div>
        <button type="submit" disabled={status === "running"} className="rounded-md bg-zinc-900 px-3 py-1.5 text-white disabled:opacity-60">
          {status === "running" ? "Processando relatório..." : "Consultar"}
        </button>
      </form>

      {status === "error" ? <p className="text-sm text-red-600">Não foi possível concluir a consulta.</p> : null}

      {result ? (
        result.status === "FAILED" ? (
          <p className="text-sm text-red-600">Falhou: {result.failureReason}</p>
        ) : (
          <div className="overflow-x-auto rounded-lg border border-zinc-200 bg-white">
            <table className="w-full text-left text-sm">
              <thead className="text-zinc-400">
                <tr>
                  {result.columns.map((column) => (
                    <th key={column} className="px-3 py-2 font-normal">
                      {column}
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {result.rows.map((row, index) => (
                  <tr key={index} className="border-t border-zinc-100">
                    {result.columns.map((column) => (
                      <td key={column} className="px-3 py-1.5">
                        {row[column]}
                      </td>
                    ))}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )
      ) : null}
    </div>
  );
}
