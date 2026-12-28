"use client";

import { createWaitlistEntry } from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { toast } from "sonner";
import { ClientPicker } from "@/components/client-picker";
import { FormError, SelectField, text, TextField } from "@/components/form";
import { useSession } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogFooter, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import { canInUnit } from "@/lib/access";
import { todayIn } from "@/lib/appointments";
import { activeServicesQuery, ANY_PROFESSIONAL, professionalsInUnitQuery } from "@/lib/booking";
import { DAY_PERIOD_LABELS, type DayPeriod } from "@/lib/labels";

export function WaitlistDialog({ onClose }: { onClose: () => void }) {
  const { profile, unit } = useSession();
  const queryClient = useQueryClient();
  const units = profile.units.filter(({ id, active }) => active && canInUnit(profile, "appointment:manage", id));
  const [unitId, setUnitId] = useState((units.find(({ id }) => id === unit?.id) ?? units[0])?.id ?? "");
  const [clientId, setClientId] = useState<string>();
  const [serviceId, setServiceId] = useState("");
  const today = todayIn(units.find(({ id }) => id === unitId)?.timeZone);
  const [firstDate, setFirstDate] = useState(today);
  const services = useQuery(activeServicesQuery);
  const professionals = useQuery(professionalsInUnitQuery(unitId));
  const mutation = useMutation({
    mutationFn: (form: FormData) => {
      const professionalId = text(form, "professionalId");
      return createWaitlistEntry({
        body: {
          unitId,
          clientId: clientId!,
          serviceId,
          professionalId: professionalId === ANY_PROFESSIONAL ? undefined : professionalId,
          firstDate,
          lastDate: text(form, "lastDate"),
          dayPeriod: text(form, "dayPeriod") as DayPeriod,
          notes: text(form, "notes") || undefined,
        },
        throwOnError: true,
      });
    },
    onSuccess: ({ data }) => {
      toast.success(`${data.client.name} está na lista de espera`);
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["waitlist"] }),
  });
  const able = (professionals.data ?? []).filter((option) => option.services.some(({ id }) => id === serviceId));

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto" aria-describedby={undefined}>
        <DialogHeader>
          <DialogTitle>Adicionar à lista de espera</DialogTitle>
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
          <div className="col-span-2">
            <ClientPicker clientId={clientId} onChange={setClientId} />
          </div>
          {units.length > 1 && (
            <SelectField
              className="col-span-2"
              label="Unidade"
              name="unitId"
              defaultValue={unitId}
              onValueChange={setUnitId}
              options={units.map(({ id, name }) => ({ value: id, label: name }))}
            />
          )}
          <SelectField
            className="col-span-2"
            label="Serviço"
            name="serviceId"
            placeholder={services.isPending ? "Carregando…" : "Escolha"}
            onValueChange={setServiceId}
            options={(services.data ?? []).map(({ id, name }) => ({ value: id, label: name }))}
          />
          <SelectField
            key={`${unitId}-${serviceId}`}
            className="col-span-2"
            label="Profissional"
            name="professionalId"
            defaultValue={ANY_PROFESSIONAL}
            options={[
              { value: ANY_PROFESSIONAL, label: "Qualquer profissional" },
              ...able.map(({ id, name }) => ({ value: id, label: name })),
            ]}
          />
          <TextField
            label="Do dia"
            name="firstDate"
            type="date"
            min={today}
            required
            value={firstDate}
            onChange={(event) => setFirstDate(event.target.value)}
          />
          <TextField label="Até o dia" name="lastDate" type="date" min={firstDate} required />
          <SelectField
            className="col-span-2"
            label="Horário preferido"
            name="dayPeriod"
            defaultValue="ANY"
            options={Object.entries(DAY_PERIOD_LABELS).map(([value, label]) => ({ value, label }))}
          />
          <TextField
            className="col-span-2"
            label="Observações"
            name="notes"
            hint="Opcional. A equipe vê, então não escreva dados de saúde."
            maxLength={300}
            error={mutation.error}
          />
          {(mutation.isError || services.isError || professionals.isError) && (
            <div className="col-span-2">
              <FormError error={mutation.error ?? services.error ?? professionals.error} />
            </div>
          )}
          <DialogFooter className="col-span-2">
            <Button type="button" variant="outline" onClick={onClose}>
              Cancelar
            </Button>
            <Button type="submit" disabled={!clientId || !serviceId || mutation.isPending}>
              Adicionar
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
