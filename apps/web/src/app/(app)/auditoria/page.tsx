"use client";

import { listAuditLogs, listPermissions } from "@agendamento-estetica/api-client";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { useId, useState } from "react";
import { LoadError, PageHeader, Pagination, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { Skeleton } from "@/components/ui/skeleton";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { can } from "@/lib/access";
import { dayBoundary, describeChanges } from "@/lib/audit";
import { ACTION_LABELS, ROLE_LABELS, type RoleCode } from "@/lib/labels";

const ANY = "tudo";
const ENTITY_TYPES = {
  appointment: "Agendamentos",
  sale: "Contas e pagamentos",
  cash_session: "Caixa",
  client: "Clientes",
  notification: "Avisos",
  consent_term: "Termos de consentimento",
  professional: "Profissionais",
  service: "Serviços",
  service_category: "Categorias de serviços",
  resource: "Salas e equipamentos",
  resource_type: "Tipos de sala e equipamento",
  report: "Relatórios baixados",
  user: "Usuários e acessos",
  role: "Perfis e permissões",
  unit: "Unidades",
};
const WHEN = new Intl.DateTimeFormat("pt-BR", { dateStyle: "short", timeStyle: "short" });

export default function AuditPage() {
  return (
    <RequirePermission permission="audit:read">
      <AuditLogs />
    </RequirePermission>
  );
}

function AuditLogs() {
  const { profile, unit } = useSession();
  const id = useId();
  const [filters, setFilters] = useState({ entityType: ANY, from: "", to: "" });
  const [position, setPosition] = useState({ page: 0, unitId: unit?.id });
  // Trocar de unidade volta para a primeira página.
  const page = position.unitId === unit?.id ? position.page : 0;
  const setPage = (next: number) => setPosition({ page: next, unitId: unit?.id });
  const change = (update: Partial<typeof filters>) => {
    setFilters({ ...filters, ...update });
    setPage(0);
  };

  const query = {
    entityType: filters.entityType === ANY ? undefined : filters.entityType,
    from: dayBoundary(filters.from),
    to: dayBoundary(filters.to, 1),
    unitId: unit?.id,
  };
  const logs = useQuery({
    queryKey: ["audit", query, page],
    queryFn: async ({ signal }) =>
      (await listAuditLogs({ query: { ...query, page, size: 20 }, signal, throwOnError: true })).data,
    placeholderData: keepPreviousData,
    staleTime: 0,
  });
  const permissions = useQuery({
    queryKey: ["permissions"],
    queryFn: async () => (await listPermissions({ throwOnError: true })).data,
    enabled: can(profile, "role:manage"),
  });
  const names = {
    units: new Map(profile.units.map((item) => [item.id, item.name])),
    permissions: new Map(permissions.data?.map((item) => [item.code, item.description])),
  };

  return (
    <>
      <PageHeader
        title="Auditoria"
        description="Os registros não podem ser alterados nem apagados. De dados pessoais, guardamos só o nome do campo alterado."
      />
      <div className="mb-4 flex flex-wrap items-end gap-3">
        <div>
          <Label htmlFor={`${id}-type`} className="mb-1.5">
            Assunto
          </Label>
          <Select value={filters.entityType} onValueChange={(entityType) => change({ entityType })}>
            <SelectTrigger id={`${id}-type`} className="bg-background">
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value={ANY}>Tudo</SelectItem>
              {Object.entries(ENTITY_TYPES).map(([type, label]) => (
                <SelectItem key={type} value={type}>
                  {label}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
        </div>
        <div>
          <Label htmlFor={`${id}-from`} className="mb-1.5">
            De
          </Label>
          <Input
            id={`${id}-from`}
            type="date"
            className="bg-background"
            max={filters.to || undefined}
            value={filters.from}
            onChange={(event) => change({ from: event.target.value })}
          />
        </div>
        <div>
          <Label htmlFor={`${id}-to`} className="mb-1.5">
            Até
          </Label>
          <Input
            id={`${id}-to`}
            type="date"
            className="bg-background"
            min={filters.from || undefined}
            value={filters.to}
            onChange={(event) => change({ to: event.target.value })}
          />
        </div>
      </div>

      {logs.isError ? (
        <LoadError error={logs.error} onRetry={() => logs.refetch()} />
      ) : !logs.data ? (
        <Skeleton className="h-64 w-full" />
      ) : logs.data.items.length === 0 ? (
        <p className="rounded-lg border bg-card p-6 text-muted-foreground">Nenhum registro com estes filtros.</p>
      ) : (
        <>
          <div className="rounded-lg border bg-card" aria-busy={logs.isPlaceholderData}>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead className="pl-4">Quando</TableHead>
                  <TableHead>Quem</TableHead>
                  <TableHead className="pr-4">O que fez</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {logs.data.items.map((log) => {
                  const aboutSelf = log.actorId !== undefined && log.actorId === log.entityId;
                  const subject = aboutSelf ? undefined : log.entityName;
                  const role = log.entityType === "role" ? Object.keys(log.changes)[0] : undefined;
                  return (
                    <TableRow key={log.id} className="align-top">
                      <TableCell className="pl-4 tabular-nums">
                        <time dateTime={log.occurredAt}>{WHEN.format(new Date(log.occurredAt))}</time>
                      </TableCell>
                      <TableCell className="whitespace-normal">{log.actorName ?? "Sistema"}</TableCell>
                      <TableCell className="pr-4 whitespace-normal">
                        {aboutSelf && log.action === "user.updated"
                          ? "Editou os próprios dados"
                          : (ACTION_LABELS[log.action] ?? log.action)}{" "}
                        <span className="font-medium">
                          {role ? (ROLE_LABELS[role as RoleCode] ?? role) : subject}
                        </span>
                        <ul className="text-muted-foreground">
                          {describeChanges(log, names).map((line) => (
                            <li key={line}>{line}</li>
                          ))}
                        </ul>
                      </TableCell>
                    </TableRow>
                  );
                })}
              </TableBody>
            </Table>
          </div>
          <Pagination {...logs.data} onChange={setPage} />
        </>
      )}
    </>
  );
}
