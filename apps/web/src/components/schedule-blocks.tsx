"use client";

import {
  deleteScheduleBlock,
  listScheduleBlocks,
  type Professional,
  type ScheduleBlock,
} from "@agendamento-estetica/api-client";
import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Plus } from "lucide-react";
import Link from "next/link";
import { useState } from "react";
import { toast } from "sonner";
import { BlockDialog } from "@/components/block-dialog";
import { LoadError, Pagination } from "@/components/page";
import { useSession } from "@/components/session-provider";
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from "@/components/ui/alert-dialog";
import { Button } from "@/components/ui/button";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { Skeleton } from "@/components/ui/skeleton";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { canInUnit } from "@/lib/access";
import { toProblem } from "@/lib/problem";
import { formatBlock } from "@/lib/schedule";
import { usePage } from "@/lib/use-page";
import { cn } from "@/lib/utils";

/** Bloqueios da unidade escolhida no topo ou, com um profissional, tudo o que fecha a agenda dele. */
export function ScheduleBlocks({ professional, className }: { professional?: Professional; className?: string }) {
  const { profile, unit } = useSession();
  const queryClient = useQueryClient();
  const unitId = professional ? undefined : unit?.id;
  const [page, setPage] = usePage(unitId);
  const [period, setPeriod] = useState("proximos");
  // Fixo enquanto a tela está aberta, para que a consulta não mude a cada renderização.
  const [now] = useState(() => new Date().toISOString());
  const [creating, setCreating] = useState(false);
  const [removing, setRemoving] = useState<ScheduleBlock>();
  const query = { unitId, professionalId: professional?.id, from: period === "todos" ? undefined : now };
  const blocks = useQuery({
    queryKey: ["schedule-blocks", query, page],
    queryFn: async () =>
      (await listScheduleBlocks({ query: { ...query, page, size: 20 }, throwOnError: true })).data,
    placeholderData: keepPreviousData,
  });
  const remove = useMutation({
    mutationFn: ({ id }: ScheduleBlock) => deleteScheduleBlock({ path: { id }, throwOnError: true }),
    onSuccess: () => toast.success("Período liberado"),
    onError: (error) => toast.error(toProblem(error).detail),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["schedule-blocks"] }),
  });
  const units = (professional?.units ?? profile.units).filter(
    ({ id, active }) => active && canInUnit(profile, "schedule-block:manage", id),
  );

  return (
    <section aria-label="Folgas e bloqueios" className={cn(professional && "rounded-lg border bg-card p-6", className)}>
      <div className="mb-4 flex flex-wrap items-center gap-2">
        {professional && <h2 className="mr-auto font-semibold">Folgas e bloqueios</h2>}
        <Select
          value={period}
          onValueChange={(value) => {
            setPeriod(value);
            setPage(0);
          }}
        >
          <SelectTrigger aria-label="Período" className="bg-background">
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value="proximos">Atuais e próximos</SelectItem>
            <SelectItem value="todos">Todos</SelectItem>
          </SelectContent>
        </Select>
        {units.length > 0 && (
          <Button className={professional ? undefined : "ml-auto"} onClick={() => setCreating(true)}>
            <Plus /> Novo bloqueio
          </Button>
        )}
      </div>
      {blocks.isError ? (
        <LoadError error={blocks.error} onRetry={() => blocks.refetch()} />
      ) : !blocks.data ? (
        <Skeleton className="h-32 w-full" />
      ) : blocks.data.items.length === 0 ? (
        <p className={cn("text-muted-foreground", !professional && "rounded-lg border bg-card p-6")}>
          Nenhum bloqueio neste período.
        </p>
      ) : (
        <>
          <div className="rounded-lg border bg-card" aria-busy={blocks.isPlaceholderData}>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead className="pl-4">Quando</TableHead>
                  <TableHead>Quem</TableHead>
                  <TableHead>Unidade</TableHead>
                  <TableHead>Motivo</TableHead>
                  <TableHead className="pr-4">
                    <span className="sr-only">Ações</span>
                  </TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {blocks.data.items.map((block) => (
                  <TableRow key={block.id}>
                    <TableCell className="min-w-44 pl-4 whitespace-normal tabular-nums">{formatBlock(block)}</TableCell>
                    <TableCell className="whitespace-normal">
                      {!block.professional ? (
                        "Unidade inteira"
                      ) : professional ? (
                        block.professional.name
                      ) : (
                        <Link
                          href={`/profissionais/${block.professional.id}`}
                          className="rounded-sm underline-offset-4 outline-none hover:underline focus-visible:ring-[3px] focus-visible:ring-ring/50"
                        >
                          {block.professional.name}
                        </Link>
                      )}
                    </TableCell>
                    <TableCell className="whitespace-normal">{block.unit.name}</TableCell>
                    <TableCell className="whitespace-normal">{block.reason}</TableCell>
                    <TableCell className="pr-4 text-right">
                      {canInUnit(profile, "schedule-block:manage", block.unit.id) && (
                        <Button
                          variant="ghost"
                          size="sm"
                          aria-label={`Liberar ${formatBlock(block)}`}
                          onClick={() => setRemoving(block)}
                        >
                          Liberar
                        </Button>
                      )}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </div>
          <Pagination {...blocks.data} onChange={setPage} />
        </>
      )}
      {creating && <BlockDialog units={units} professional={professional} onClose={() => setCreating(false)} />}
      <AlertDialog open={!!removing} onOpenChange={(open) => !open && setRemoving(undefined)}>
        {removing && (
          <AlertDialogContent>
            <AlertDialogHeader>
              <AlertDialogTitle>Liberar este período?</AlertDialogTitle>
              <AlertDialogDescription>
                {removing.professional?.name ?? removing.unit.name}: {formatBlock(removing)}. O bloqueio é apagado.
              </AlertDialogDescription>
            </AlertDialogHeader>
            <AlertDialogFooter>
              <AlertDialogCancel>Cancelar</AlertDialogCancel>
              <AlertDialogAction onClick={() => remove.mutate(removing)}>Liberar período</AlertDialogAction>
            </AlertDialogFooter>
          </AlertDialogContent>
        )}
      </AlertDialog>
    </section>
  );
}
