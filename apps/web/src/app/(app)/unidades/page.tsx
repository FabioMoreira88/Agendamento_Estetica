"use client";

import { listUnits, updateUnit, type Unit } from "@agendamento-estetica/api-client";
import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Plus } from "lucide-react";
import { useState } from "react";
import { toast } from "sonner";
import { LoadError, PageHeader, Pagination, RequirePermission } from "@/components/page";
import { PROFILE_KEY } from "@/components/session-provider";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { TIME_ZONES } from "@/lib/labels";
import { toProblem } from "@/lib/problem";
import { UnitDialog } from "./unit-dialog";

export default function UnitsPage() {
  return (
    <RequirePermission permission="unit:manage">
      <Units />
    </RequirePermission>
  );
}

function Units() {
  const queryClient = useQueryClient();
  const [page, setPage] = useState(0);
  const [dialog, setDialog] = useState<{ unit?: Unit }>();
  const units = useQuery({
    queryKey: ["units", page],
    queryFn: async () => (await listUnits({ query: { page, size: 20 }, throwOnError: true })).data,
    placeholderData: keepPreviousData,
  });
  const setActive = useMutation({
    mutationFn: ({ unit, active }: { unit: Unit; active: boolean }) =>
      updateUnit({ path: { id: unit.id }, body: { version: unit.version, active }, throwOnError: true }),
    onSuccess: (_, { unit, active }) => toast.success(`${unit.name} foi ${active ? "reativada" : "desativada"}`),
    onError: (error) => toast.error(toProblem(error).detail),
    onSettled: async () => {
      await queryClient.invalidateQueries({ queryKey: ["units"] });
      await queryClient.invalidateQueries({ queryKey: PROFILE_KEY });
    },
  });

  return (
    <>
      <PageHeader title="Unidades" description="Uma unidade desativada some das escolhas, mas mantém o histórico.">
        <Button onClick={() => setDialog({})}>
          <Plus /> Nova unidade
        </Button>
      </PageHeader>
      {units.isError ? (
        <LoadError error={units.error} onRetry={() => units.refetch()} />
      ) : !units.data ? (
        <Skeleton className="h-64 w-full" />
      ) : units.data.items.length === 0 ? (
        <p className="rounded-lg border bg-card p-6 text-muted-foreground">
          Nenhuma unidade cadastrada. Crie a primeira para poder definir onde cada pessoa atua.
        </p>
      ) : (
        <>
          <div className="rounded-lg border bg-card">
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead className="pl-4">Unidade</TableHead>
                  <TableHead>Telefone</TableHead>
                  <TableHead>Fuso horário</TableHead>
                  <TableHead>Situação</TableHead>
                  <TableHead className="pr-4">
                    <span className="sr-only">Ações</span>
                  </TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {units.data.items.map((unit) => (
                  <TableRow key={unit.id}>
                    <TableCell className="pl-4 whitespace-normal">
                      <span className="block font-medium">{unit.name}</span>
                      <span className="block text-muted-foreground">{formatAddress(unit)}</span>
                    </TableCell>
                    <TableCell>{unit.phone}</TableCell>
                    <TableCell className="whitespace-normal">{TIME_ZONES[unit.timeZone] ?? unit.timeZone}</TableCell>
                    <TableCell>
                      <Badge variant="outline" className={unit.active ? "border-success/40 text-success" : undefined}>
                        {unit.active ? "Ativa" : "Desativada"}
                      </Badge>
                    </TableCell>
                    <TableCell className="pr-4 text-right">
                      <Button
                        variant="ghost"
                        size="sm"
                        aria-label={`Editar ${unit.name}`}
                        onClick={() => setDialog({ unit })}
                      >
                        Editar
                      </Button>
                      <Button
                        variant="ghost"
                        size="sm"
                        aria-label={`${unit.active ? "Desativar" : "Reativar"} ${unit.name}`}
                        disabled={setActive.isPending}
                        onClick={() => setActive.mutate({ unit, active: !unit.active })}
                      >
                        {unit.active ? "Desativar" : "Reativar"}
                      </Button>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </div>
          <Pagination {...units.data} onChange={setPage} />
        </>
      )}
      {dialog && <UnitDialog unit={dialog.unit} onClose={() => setDialog(undefined)} />}
    </>
  );
}

function formatAddress({ address }: Unit): string {
  if (!address) return "";
  const street = [address.street, address.number, address.complement].filter(Boolean).join(", ");
  const city = [address.city, address.state].filter(Boolean).join("/");
  return [street, address.district, city].filter(Boolean).join(" · ");
}
