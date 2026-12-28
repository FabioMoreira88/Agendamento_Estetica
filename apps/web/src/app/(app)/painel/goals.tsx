"use client";

import { changeProfessionalGoal, listGoals, type GoalMeasure, type GoalProgress } from "@agendamento-estetica/api-client";
import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ChevronLeft, ChevronRight } from "lucide-react";
import { useState } from "react";
import { toast } from "sonner";
import { FormError, text, TextField } from "@/components/form";
import { LoadError } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Skeleton } from "@/components/ui/skeleton";
import { canInUnit } from "@/lib/access";
import { formatMoney, formatMonth, MONEY_INPUT, parseMoney, toMoneyInput } from "@/lib/format";
import { shiftMonth } from "@/lib/payable";

/** Tem o próprio mês, porque uma meta não faz sentido em um período qualquer. */
export function Goals({ currentMonth }: { currentMonth: string }) {
  const { profile, unit } = useSession();
  const [month, setMonth] = useState(currentMonth);
  const [editing, setEditing] = useState<GoalProgress>();
  const goals = useQuery({
    queryKey: ["dashboard", "goals", unit?.id, month],
    queryFn: async ({ signal }) =>
      (await listGoals({ query: { unitId: unit?.id, month }, signal, throwOnError: true })).data,
    placeholderData: keepPreviousData,
    staleTime: 0,
  });

  return (
    <section aria-labelledby="goals-title" className="mt-8">
      <div className="mb-3 flex flex-wrap items-center justify-between gap-3">
        <h2 id="goals-title" className="font-semibold">
          Metas dos profissionais
        </h2>
        <div className="flex items-center gap-2">
          <Button
            variant="outline"
            size="icon"
            aria-label="Mês anterior"
            onClick={() => setMonth(shiftMonth(month, -1))}
          >
            <ChevronLeft />
          </Button>
          <p aria-live="polite" className="min-w-36 text-center font-medium">
            {formatMonth(`${month}-01`)}
          </p>
          <Button variant="outline" size="icon" aria-label="Próximo mês" onClick={() => setMonth(shiftMonth(month, 1))}>
            <ChevronRight />
          </Button>
        </div>
      </div>
      {goals.isError ? (
        <LoadError error={goals.error} onRetry={() => goals.refetch()} />
      ) : !goals.data ? (
        <Skeleton className="h-40 w-full" />
      ) : goals.data.length === 0 ? (
        <p className="rounded-lg border bg-card p-6 text-muted-foreground">Nenhum profissional ativo.</p>
      ) : (
        <ul className="divide-y rounded-lg border bg-card" aria-busy={goals.isPlaceholderData}>
          {goals.data.map((goal) => (
            <li
              key={goal.professionalId + goal.unitId}
              className="grid grid-cols-1 items-center gap-x-6 gap-y-3 p-4 sm:grid-cols-[1fr_1fr_1fr_auto]"
            >
              <p className="min-w-0 font-medium break-words">
                {goal.professional}
                {!unit && profile.units.length > 1 && (
                  <span className="block text-sm font-normal text-muted-foreground">{goal.unit}</span>
                )}
              </p>
              <Measure label="Faturamento" measure={goal.revenue} format={formatMoney} />
              <Measure
                label="Atendimentos"
                measure={goal.appointments}
                format={(value) => value.toLocaleString("pt-BR")}
              />
              {month >= currentMonth && canInUnit(profile, "professional:manage", goal.unitId) && (
                <Button
                  variant="outline"
                  size="sm"
                  className="justify-self-start"
                  disabled={goals.isPlaceholderData}
                  aria-label={`Mudar a meta de ${goal.professional} em ${goal.unit}`}
                  onClick={() => setEditing(goal)}
                >
                  Mudar meta
                </Button>
              )}
            </li>
          ))}
        </ul>
      )}
      {editing && <GoalDialog goal={editing} month={month} onClose={() => setEditing(undefined)} />}
    </section>
  );
}

function Measure({
  label,
  measure: { achieved, goal, percent },
  format,
}: {
  label: string;
  measure: GoalMeasure;
  format: (value: number) => string;
}) {
  return (
    <div className="min-w-0 text-sm">
      <p className="text-muted-foreground">{label}</p>
      <p className="tabular-nums">
        <span className="font-medium">{format(achieved)}</span>
        {goal === undefined ? (
          <span className="text-muted-foreground">, sem meta</span>
        ) : (
          <span className="text-muted-foreground">
            {" "}
            de {format(goal)} ({percent}%)
          </span>
        )}
      </p>
      {percent !== undefined && (
        <div aria-hidden className="mt-1.5 h-2 overflow-hidden rounded-full bg-chart/20">
          <div className="h-full rounded-full bg-chart" style={{ width: `${Math.min(percent, 100)}%` }} />
        </div>
      )}
    </div>
  );
}

function GoalDialog({ goal, month, onClose }: { goal: GoalProgress; month: string; onClose: () => void }) {
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: (form: FormData) =>
      changeProfessionalGoal({
        path: { id: goal.professionalId },
        body: {
          unitId: goal.unitId,
          month,
          revenue: parseMoney(text(form, "revenue")),
          appointments: Number(text(form, "appointments")) || undefined,
        },
        throwOnError: true,
      }),
    onSuccess: () => {
      toast.success("Meta salva");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["dashboard", "goals"] }),
  });
  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Meta de {goal.professional}</DialogTitle>
          <DialogDescription>
            Vale para cada mês, de {formatMonth(`${month}-01`)} em diante, em {goal.unit}. Deixe um campo vazio para ficar
            sem aquela meta.
          </DialogDescription>
        </DialogHeader>
        <form
          method="post"
          autoComplete="off"
          className="grid grid-cols-1 gap-4"
          onSubmit={(event) => {
            event.preventDefault();
            mutation.mutate(new FormData(event.currentTarget));
          }}
        >
          <div className="grid grid-cols-1 items-start gap-4 sm:grid-cols-2">
            <TextField
              label="Faturamento por mês, em reais"
              name="revenue"
              {...MONEY_INPUT}
              defaultValue={toMoneyInput(goal.revenue.goal)}
              error={mutation.error}
            />
            <TextField
              label="Atendimentos por mês"
              name="appointments"
              type="number"
              min={1}
              max={10000}
              defaultValue={goal.appointments.goal}
              error={mutation.error}
            />
          </div>
          <FormError error={mutation.error} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Voltar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              Salvar meta
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
