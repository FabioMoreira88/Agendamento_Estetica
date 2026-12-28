"use client";

import {
  exportReport,
  getReport,
  listProfessionals,
  listReports,
  listServices,
  type Report,
  type ReportDescription,
} from "@agendamento-estetica/api-client";
import { keepPreviousData, useMutation, useQuery } from "@tanstack/react-query";
import { Download } from "lucide-react";
import { useParams } from "next/navigation";
import { useId, useState } from "react";
import { toast } from "sonner";
import { BackLink } from "@/components/back-link";
import { ClientPicker } from "@/components/client-picker";
import { LoadError, PageHeader, Pagination, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { Skeleton } from "@/components/ui/skeleton";
import { Table, TableBody, TableCell, TableFooter, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { can } from "@/lib/access";
import { todayIn } from "@/lib/card";
import { monthPeriod } from "@/lib/cash-flow";
import { everyPage } from "@/lib/pages";
import { toProblem } from "@/lib/problem";
import { fileName, formatCell, isNumeric, REPORT_PATHS } from "@/lib/reports";
import { usePage } from "@/lib/use-page";
import { cn } from "@/lib/utils";

const ANY = "ANY";

export default function ReportPage() {
  return (
    <RequirePermission permission="report:read">
      <BackLink href="/relatorios">Relatórios</BackLink>
      <FindReport />
    </RequirePermission>
  );
}

function FindReport() {
  const { tipo } = useParams<{ tipo: string }>();
  const reports = useQuery({
    queryKey: ["reports"],
    queryFn: async () => (await listReports({ throwOnError: true })).data,
  });
  if (reports.isError) return <LoadError error={reports.error} onRetry={() => reports.refetch()} />;
  if (!reports.data) return <Skeleton className="h-96 w-full" />;
  const report = reports.data.find(({ type }) => REPORT_PATHS[type] === tipo);
  if (!report) {
    return (
      <PageHeader title="Relatório não encontrado" description="Ele não existe ou seu perfil não permite abri-lo." />
    );
  }
  return <ReportView report={report} />;
}

function ReportView({ report: { type, title, description, filters } }: { report: ReportDescription }) {
  const { profile, unit } = useSession();
  const id = useId();
  const [page, setPage] = usePage(unit?.id);
  const [period, setPeriod] = useState(() =>
    monthPeriod(todayIn((unit ?? profile.units[0])?.timeZone ?? "America/Sao_Paulo")),
  );
  const [chosen, setChosen] = useState<{ clientId?: string; professionalId?: string; serviceId?: string }>({});
  const change = (apply: () => void) => {
    apply();
    setPage(0);
  };

  const picksClient = filters.includes("CLIENT") && can(profile, "client:read");
  const picksProfessional = filters.includes("PROFESSIONAL") && can(profile, "professional:read");
  const picksService = filters.includes("SERVICE") && can(profile, "catalog:read");
  const professionals = useQuery({
    queryKey: ["professionals", "names"],
    queryFn: () => everyPage((page) => listProfessionals({ query: { page, size: 100 }, throwOnError: true })),
    enabled: picksProfessional,
  });
  const services = useQuery({
    queryKey: ["services", "names"],
    queryFn: () => everyPage((page) => listServices({ query: { page, size: 100 }, throwOnError: true })),
    enabled: picksService,
  });

  const query = { unitId: unit?.id, ...(filters.includes("PERIOD") ? period : {}), ...chosen };
  const report = useQuery({
    queryKey: ["reports", type, query, page],
    queryFn: async ({ signal }) =>
      (await getReport({ path: { type }, query: { ...query, page }, signal, throwOnError: true })).data,
    placeholderData: keepPreviousData,
    staleTime: 0,
  });
  const download = useMutation({
    mutationFn: async (format: "XLSX" | "PDF") => {
      const { data, response } = await exportReport({
        path: { type },
        query: { ...query, format },
        parseAs: "blob",
        throwOnError: true,
      });
      save(data, fileName(response.headers.get("Content-Disposition")) ?? `${title}.${format.toLowerCase()}`);
    },
    onError: (error) => toast.error(toProblem(error).detail),
  });
  const empty = !report.data || report.data.totalItems === 0;

  return (
    <>
      <PageHeader title={title} description={`${description}.`}>
        <div className="flex flex-wrap gap-2">
          {(["XLSX", "PDF"] as const).map((format) => (
            <Button
              key={format}
              variant="outline"
              disabled={download.isPending || report.isPlaceholderData || report.isError || empty}
              onClick={() => download.mutate(format)}
            >
              <Download aria-hidden />
              {download.isPending && download.variables === format
                ? "Gerando…"
                : format === "XLSX"
                  ? "Baixar Excel"
                  : "Baixar PDF"}
            </Button>
          ))}
        </div>
      </PageHeader>

      <div className="mb-4 flex flex-wrap items-end gap-3">
        {filters.includes("PERIOD") &&
          (["from", "to"] as const).map((side) => (
            <div key={side}>
              <Label htmlFor={`${id}-${side}`} className="mb-1.5">
                {side === "from" ? "De" : "Até"}
              </Label>
              <Input
                id={`${id}-${side}`}
                type="date"
                className="bg-background"
                value={period[side]}
                onChange={({ target }) =>
                  target.value && change(() => setPeriod({ ...period, [side]: target.value }))
                }
              />
            </div>
          ))}
        {picksProfessional && (
          <OptionFilter
            label="Profissional"
            options={professionals.data ?? []}
            value={chosen.professionalId}
            onChange={(professionalId) => change(() => setChosen({ ...chosen, professionalId }))}
          />
        )}
        {picksService && (
          <OptionFilter
            label="Serviço"
            options={services.data ?? []}
            value={chosen.serviceId}
            onChange={(serviceId) => change(() => setChosen({ ...chosen, serviceId }))}
          />
        )}
        {picksClient && (
          <div className="w-full sm:w-72">
            <ClientPicker
              clientId={chosen.clientId}
              onChange={(clientId) => change(() => setChosen({ ...chosen, clientId }))}
            />
          </div>
        )}
      </div>

      {report.isError ? (
        <LoadError error={report.error} onRetry={() => report.refetch()} />
      ) : !report.data ? (
        <Skeleton className="h-64 w-full" />
      ) : report.data.totalItems === 0 ? (
        <p className="rounded-lg border bg-card p-6 text-muted-foreground">Nada encontrado com estes filtros.</p>
      ) : (
        <>
          <ReportTable report={report.data} busy={report.isPlaceholderData} />
          <Pagination {...report.data} onChange={setPage} />
        </>
      )}
    </>
  );
}

function OptionFilter({
  label,
  options,
  value,
  onChange,
}: {
  label: string;
  options: { id: string; name: string }[];
  value: string | undefined;
  onChange: (id: string | undefined) => void;
}) {
  const id = useId();
  return (
    <div className="max-w-full">
      <Label htmlFor={id} className="mb-1.5">
        {label}
      </Label>
      <Select value={value ?? ANY} onValueChange={(next) => onChange(next === ANY ? undefined : next)}>
        <SelectTrigger id={id} className="max-w-full bg-background">
          <SelectValue />
        </SelectTrigger>
        <SelectContent>
          <SelectItem value={ANY}>Todos</SelectItem>
          {options.map((option) => (
            <SelectItem key={option.id} value={option.id}>
              {option.name}
            </SelectItem>
          ))}
        </SelectContent>
      </Select>
    </div>
  );
}

function ReportTable({ report: { title, columns, rows, totals, page }, busy }: { report: Report; busy: boolean }) {
  const align = (index: number) =>
    cn("first:pl-4 last:pr-4", isNumeric(columns[index]!.kind) && "text-right tabular-nums");
  return (
    <div className="rounded-lg border bg-card" aria-busy={busy}>
      <Table aria-label={title}>
        <TableHeader>
          <TableRow>
            {columns.map(({ label }, index) => (
              <TableHead key={label} className={align(index)}>
                {label}
              </TableHead>
            ))}
          </TableRow>
        </TableHeader>
        <TableBody>
          {rows.map((row, line) => (
            <TableRow key={`${page}-${line}`}>
              {row.map((value, index) => (
                <TableCell
                  key={columns[index]!.label}
                  className={cn(align(index), columns[index]!.kind === "TEXT" && "min-w-32 whitespace-normal")}
                >
                  {formatCell(value, columns[index]!.kind)}
                </TableCell>
              ))}
            </TableRow>
          ))}
        </TableBody>
        {totals && (
          <TableFooter>
            <TableRow>
              {columns.map(({ label, kind }, index) => (
                <TableCell key={label} className={align(index)}>
                  {index === 0 ? "Total" : formatCell(totals[index], kind)}
                </TableCell>
              ))}
            </TableRow>
          </TableFooter>
        )}
      </Table>
    </div>
  );
}

function save(file: Blob, name: string) {
  const url = URL.createObjectURL(file);
  const link = document.createElement("a");
  link.href = url;
  link.download = name;
  link.click();
  URL.revokeObjectURL(url);
}
