"use client";

import {
  createScheduleBlock,
  listProfessionals,
  type Professional,
  type UnitSummary,
} from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useId, useState } from "react";
import { toast } from "sonner";
import { FormError, SelectField, text, TextField } from "@/components/form";
import { useSession } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { Dialog, DialogContent, DialogFooter, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import { Label } from "@/components/ui/label";
import { everyPage } from "@/lib/pages";
import { blockPeriod } from "@/lib/schedule";

const WHOLE_UNIT = "UNIT";

export function BlockDialog({
  units,
  professional,
  onClose,
}: {
  units: UnitSummary[];
  professional?: Professional;
  onClose: () => void;
}) {
  const { unit } = useSession();
  const queryClient = useQueryClient();
  const id = useId();
  const [unitId, setUnitId] = useState(units.find(({ id }) => id === unit?.id)?.id ?? units[0]?.id ?? "");
  const [firstDay, setFirstDay] = useState("");
  const [wholeDays, setWholeDays] = useState(true);
  const professionals = useQuery({
    queryKey: ["professionals", "in-unit", unitId],
    queryFn: () =>
      everyPage((page) => listProfessionals({ query: { unitId, active: true, page, size: 100 }, throwOnError: true })),
    enabled: !professional && !!unitId,
  });
  const mutation = useMutation({
    mutationFn: (form: FormData) => {
      const who = text(form, "professionalId");
      const times = wholeDays ? undefined : { from: text(form, "startTime"), to: text(form, "endTime") };
      return createScheduleBlock({
        body: {
          unitId,
          professionalId: professional?.id ?? (who === WHOLE_UNIT ? undefined : who),
          ...blockPeriod(text(form, "startDate"), text(form, "endDate"), times),
          reason: text(form, "reason"),
        },
        throwOnError: true,
      });
    },
    onSuccess: () => {
      toast.success("Período bloqueado");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["schedule-blocks"] }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto" aria-describedby={undefined}>
        <DialogHeader>
          <DialogTitle>{professional ? `Bloquear a agenda de ${professional.name}` : "Novo bloqueio"}</DialogTitle>
        </DialogHeader>
        <form
          method="post"
          autoComplete="off"
          className="grid grid-cols-2 gap-4"
          onSubmit={(event) => {
            event.preventDefault();
            mutation.mutate(new FormData(event.currentTarget));
          }}
        >
          <SelectField
            className="col-span-2"
            label="Unidade"
            name="unitId"
            hint={
              professional && professional.units.length > 1
                ? "O bloqueio vale só nesta unidade. Em férias, repita nas outras."
                : undefined
            }
            defaultValue={unitId}
            onValueChange={setUnitId}
            options={units.map(({ id, name }) => ({ value: id, label: name }))}
          />
          {!professional && (
            <SelectField
              key={unitId}
              className="col-span-2"
              label="Quem não atende"
              name="professionalId"
              placeholder={professionals.isPending ? "Carregando…" : "Escolha"}
              required
              options={[
                { value: WHOLE_UNIT, label: "Unidade inteira" },
                ...(professionals.data ?? []).map(({ id, name }) => ({ value: id, label: name })),
              ]}
            />
          )}
          <TextField
            label="Do dia"
            name="startDate"
            type="date"
            required
            onChange={(event) => setFirstDay(event.target.value)}
          />
          <TextField key={firstDay} label="Até o dia" name="endDate" type="date" min={firstDay} defaultValue={firstDay} required />
          <div className="col-span-2 flex items-center gap-2">
            <Checkbox
              id={`${id}-whole`}
              checked={wholeDays}
              onCheckedChange={(checked) => setWholeDays(checked === true)}
            />
            <Label htmlFor={`${id}-whole`} className="font-normal">
              Dia inteiro
            </Label>
          </div>
          {!wholeDays && (
            <>
              <TextField label="Das" name="startTime" type="time" required />
              <TextField label="Até as" name="endTime" type="time" required />
            </>
          )}
          <TextField
            className="col-span-2"
            label="Motivo"
            name="reason"
            hint="Opcional. A equipe vê, então não escreva dados de saúde."
            maxLength={200}
            error={mutation.error}
          />
          {(mutation.isError || professionals.isError) && (
            <div className="col-span-2">
              <FormError error={mutation.error ?? professionals.error} />
            </div>
          )}
          <DialogFooter className="col-span-2">
            <Button type="button" variant="outline" onClick={onClose}>
              Cancelar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              Bloquear
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
