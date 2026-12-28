"use client";

import { listReports } from "@agendamento-estetica/api-client";
import { useQuery } from "@tanstack/react-query";
import { ChevronRight } from "lucide-react";
import Link from "next/link";
import { LoadError, PageHeader, RequirePermission } from "@/components/page";
import { Skeleton } from "@/components/ui/skeleton";
import { REPORT_PATHS } from "@/lib/reports";

export default function ReportsPage() {
  return (
    <RequirePermission permission="report:read">
      <PageHeader title="Relatórios" description="Escolha um relatório para filtrar, conferir na tela e baixar." />
      <ReportList />
    </RequirePermission>
  );
}

function ReportList() {
  const reports = useQuery({
    queryKey: ["reports"],
    queryFn: async () => (await listReports({ throwOnError: true })).data,
  });
  if (reports.isError) return <LoadError error={reports.error} onRetry={() => reports.refetch()} />;
  if (!reports.data) return <Skeleton className="h-96 w-full" />;
  return (
    <ul className="divide-y rounded-lg border bg-card">
      {reports.data.map(({ type, title, description }) => (
        <li key={type}>
          <Link
            href={`/relatorios/${REPORT_PATHS[type]}`}
            className="flex items-center justify-between gap-4 p-4 outline-none hover:bg-accent/60 focus-visible:ring-[3px] focus-visible:ring-ring/50"
          >
            <span>
              <span className="block font-medium">{title}</span>
              <span className="block text-sm text-muted-foreground">{description}</span>
            </span>
            <ChevronRight className="size-4 shrink-0 text-muted-foreground" aria-hidden />
          </Link>
        </li>
      ))}
    </ul>
  );
}
