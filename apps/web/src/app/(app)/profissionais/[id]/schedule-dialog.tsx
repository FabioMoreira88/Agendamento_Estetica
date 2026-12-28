"use client";

import {
  updateSchedule,
  type Professional,
  type UnitSummary,
  type WorkPeriodRequest,
} from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { Copy, Plus, X } from "lucide-react";
import { useState } from "react";
import { toast } from "sonner";
import { FormError } from "@/components/form";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { DAY_LABELS, DAYS, type Day } from "@/lib/labels";
import { copyDay, describeAffected } from "@/lib/schedule";

const TUESDAY_TO_FRIDAY: Day[] = ["TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY"];

export function ScheduleDialog({
  professional,
  unit,
  onClose,
}: {
  professional: Professional;
  unit: UnitSummary;
  onClose: () => void;
}) {
  const queryClient = useQueryClient();
  const [periods, setPeriods] = useState<WorkPeriodRequest[]>(() =>
    professional.schedule
      .filter((period) => period.unitId === unit.id)
      .map(({ day, startsAt, endsAt }) => ({ day, startsAt, endsAt })),
  );
  const mutation = useMutation({
    mutationFn: () =>
      updateSchedule({
        path: { id: professional.id },
        body: { version: professional.version, unitId: unit.id, periods },
        throwOnError: true,
      }),
    onSuccess: ({ data }) => {
      toast.success("Horários salvos");
      if (data.affectedAppointments) toast.warning(describeAffected(data.affectedAppointments));
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["professionals"] }),
  });
  const change = (index: number, value: Partial<WorkPeriodRequest>) =>
    setPeriods(periods.map((period, position) => (position === index ? { ...period, ...value } : period)));

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto sm:max-w-xl">
        <DialogHeader>
          <DialogTitle>Horários de {professional.name}</DialogTitle>
          <DialogDescription>
            Em {unit.name}, toda semana. Para o almoço, use dois períodos no mesmo dia.
          </DialogDescription>
        </DialogHeader>
        <form
          method="post"
          onSubmit={(event) => {
            event.preventDefault();
            mutation.mutate();
          }}
        >
          <ul className="divide-y">
            {DAYS.map((day) => {
              const inDay = periods.flatMap((period, index) => (period.day === day ? [{ period, index }] : []));
              return (
                <li key={day} className="flex flex-col gap-x-4 gap-y-2 py-3 sm:flex-row">
                  <span className="w-18 shrink-0 text-sm sm:pt-2 font-medium">{DAY_LABELS[day]}</span>
                  <div className="flex grow flex-col items-start gap-2">
                    {inDay.map(({ period, index }, position) => (
                      <div key={position} className="flex w-full items-center gap-2 sm:w-auto">
                        <Input
                          type="time"
                          aria-label={`${DAY_LABELS[day]}, início do período ${position + 1}`}
                          className="min-w-0 sm:w-32"
                          required
                          value={period.startsAt}
                          onChange={(event) => change(index, { startsAt: event.target.value })}
                        />
                        <span className="text-sm text-muted-foreground">às</span>
                        <Input
                          type="time"
                          aria-label={`${DAY_LABELS[day]}, fim do período ${position + 1}`}
                          className="min-w-0 sm:w-32"
                          required
                          value={period.endsAt}
                          onChange={(event) => change(index, { endsAt: event.target.value })}
                        />
                        <Button
                          type="button"
                          variant="ghost"
                          size="icon"
                          aria-label={`${DAY_LABELS[day]}, remover período ${position + 1}`}
                          onClick={() => setPeriods(periods.filter((_, other) => other !== index))}
                        >
                          <X />
                        </Button>
                      </div>
                    ))}
                    <div className="flex flex-wrap gap-1">
                      <Button
                        type="button"
                        variant="ghost"
                        size="sm"
                        aria-label={`${DAY_LABELS[day]}, adicionar período`}
                        onClick={() => setPeriods([...periods, { day, startsAt: "", endsAt: "" }])}
                      >
                        <Plus /> {inDay.length === 0 ? "Trabalha neste dia" : "Outro período"}
                      </Button>
                      {day === "MONDAY" && inDay.length > 0 && (
                        <Button
                          type="button"
                          variant="ghost"
                          size="sm"
                          onClick={() => setPeriods(copyDay(periods, "MONDAY", TUESDAY_TO_FRIDAY))}
                        >
                          <Copy /> Repetir de terça a sexta
                        </Button>
                      )}
                    </div>
                  </div>
                </li>
              );
            })}
          </ul>
          <FormError error={mutation.error} />
          <DialogFooter className="mt-4">
            <Button type="button" variant="outline" onClick={onClose}>
              Cancelar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              Salvar horários
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
