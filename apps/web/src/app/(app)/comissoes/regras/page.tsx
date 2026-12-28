"use client";

import { deleteCommissionRule, listCommissionRules, type CommissionRule } from "@agendamento-estetica/api-client";
import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Plus } from "lucide-react";
import { useState } from "react";
import { toast } from "sonner";
import { BackLink } from "@/components/back-link";
import { LoadError, PageHeader, Pagination, RequirePermission } from "@/components/page";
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
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { describePeriod, describeTarget, formatRate } from "@/lib/commission";
import { toProblem } from "@/lib/problem";
import { RuleDialog } from "./rule-dialog";

export default function RulesPage() {
  return (
    <RequirePermission permission="commission:manage">
      <BackLink href="/comissoes">Comissões</BackLink>
      <Rules />
    </RequirePermission>
  );
}

function Rules() {
  const queryClient = useQueryClient();
  const [page, setPage] = useState(0);
  const [editing, setEditing] = useState<CommissionRule | "new">();
  const [removing, setRemoving] = useState<CommissionRule>();
  const rules = useQuery({
    queryKey: ["commissions", "rules", page],
    queryFn: async () => (await listCommissionRules({ query: { page, size: 20 }, throwOnError: true })).data,
    placeholderData: keepPreviousData,
  });
  const remove = useMutation({
    mutationFn: ({ id }: CommissionRule) => deleteCommissionRule({ path: { id }, throwOnError: true }),
    onSuccess: () => {
      toast.success("Regra apagada");
      setPage(0);
    },
    onError: (error) => toast.error(toProblem(error).detail),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["commissions"] }),
  });

  return (
    <>
      <PageHeader
        title="Regras de comissão"
        description="Vence a primeira que se aplicar: campanha, profissional com serviço, profissional, serviço e categoria. A comissão de cada serviço fica no cadastro dele, em Serviços."
      >
        <Button onClick={() => setEditing("new")}>
          <Plus /> Nova regra
        </Button>
      </PageHeader>
      {rules.isError ? (
        <LoadError error={rules.error} onRetry={() => rules.refetch()} />
      ) : !rules.data ? (
        <Skeleton className="h-64 w-full" />
      ) : rules.data.items.length === 0 ? (
        <p className="rounded-lg border bg-card p-6 text-muted-foreground">
          Nenhuma regra ainda. Por enquanto, vale só a comissão cadastrada em cada serviço.
        </p>
      ) : (
        <div aria-busy={rules.isPlaceholderData}>
          <ul className="divide-y rounded-lg border bg-card">
            {rules.data.items.map((rule) => (
              <RuleRow
                key={rule.id}
                rule={rule}
                onEdit={() => setEditing(rule)}
                onRemove={() => setRemoving(rule)}
              />
            ))}
          </ul>
          <Pagination {...rules.data} onChange={setPage} />
        </div>
      )}
      {editing && (
        <RuleDialog rule={editing === "new" ? undefined : editing} onClose={() => setEditing(undefined)} />
      )}
      <AlertDialog open={!!removing} onOpenChange={(open) => !open && setRemoving(undefined)}>
        {removing && (
          <AlertDialogContent>
            <AlertDialogHeader>
              <AlertDialogTitle>Apagar esta regra?</AlertDialogTitle>
              <AlertDialogDescription>
                {removing.campaign?.name ?? describeTarget(removing)}: {formatRate(removing.type, removing.value)}. As
                comissões já geradas não mudam.
              </AlertDialogDescription>
            </AlertDialogHeader>
            <AlertDialogFooter>
              <AlertDialogCancel>Cancelar</AlertDialogCancel>
              <AlertDialogAction onClick={() => remove.mutate(removing)}>Apagar regra</AlertDialogAction>
            </AlertDialogFooter>
          </AlertDialogContent>
        )}
      </AlertDialog>
    </>
  );
}

function RuleRow({ rule, onEdit, onRemove }: { rule: CommissionRule; onEdit: () => void; onRemove: () => void }) {
  const { campaign, unit } = rule;
  const target = describeTarget(rule);
  const name = campaign?.name ?? target;
  return (
    <li className="flex flex-wrap items-start justify-between gap-x-6 gap-y-3 p-4">
      <div className="min-w-40 grow basis-0">
        <p className="flex flex-wrap items-center gap-2 font-medium break-words">
          {name} {campaign && <Badge variant="secondary">Campanha</Badge>}
        </p>
        {campaign && (
          <p className="text-sm tabular-nums">
            {describePeriod(campaign)}, {target}
          </p>
        )}
        <p className="text-sm text-muted-foreground">{unit?.name ?? "Todas as unidades"}</p>
      </div>
      <p className="font-medium tabular-nums">{formatRate(rule.type, rule.value)}</p>
      {rule.editable && (
        <div className="flex gap-2">
          <Button variant="outline" size="sm" aria-label={`Editar a regra ${name}`} onClick={onEdit}>
            Editar
          </Button>
          <Button variant="outline" size="sm" aria-label={`Apagar a regra ${name}`} onClick={onRemove}>
            Apagar
          </Button>
        </div>
      )}
    </li>
  );
}
