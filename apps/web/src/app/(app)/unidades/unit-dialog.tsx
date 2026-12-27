"use client";

import { createUnit, updateUnit, type Unit } from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useId, useState } from "react";
import { toast } from "sonner";
import { FormError, text, TextField } from "@/components/form";
import { PROFILE_KEY } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogFooter, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import { Label } from "@/components/ui/label";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { STATES, TIME_ZONES } from "@/lib/labels";

const NO_STATE = "nenhum";

export function UnitDialog({ unit, onClose }: { unit: Unit | undefined; onClose: () => void }) {
  const queryClient = useQueryClient();
  const id = useId();
  const [timeZone, setTimeZone] = useState(unit?.timeZone ?? "America/Sao_Paulo");
  const [state, setState] = useState(unit?.address?.state ?? NO_STATE);
  const zones = { ...(timeZone in TIME_ZONES ? {} : { [timeZone]: timeZone }), ...TIME_ZONES };

  const mutation = useMutation({
    mutationFn: async (form: FormData) => {
      const optional = (name: string) => text(form, name) || undefined;
      const body = {
        name: text(form, "name"),
        timeZone,
        address: {
          postalCode: optional("address.postalCode"),
          street: optional("address.street"),
          number: optional("address.number"),
          complement: optional("address.complement"),
          district: optional("address.district"),
          city: optional("address.city"),
          state: state === NO_STATE ? undefined : state,
        },
      };
      if (unit) {
        await updateUnit({
          path: { id: unit.id },
          body: { ...body, phone: text(form, "phone"), version: unit.version },
          throwOnError: true,
        });
      } else {
        await createUnit({ body: { ...body, phone: optional("phone") }, throwOnError: true });
      }
    },
    onSuccess: () => {
      toast.success(unit ? "Unidade salva" : "Unidade criada");
      onClose();
    },
    onSettled: async () => {
      await queryClient.invalidateQueries({ queryKey: ["units"] });
      await queryClient.invalidateQueries({ queryKey: PROFILE_KEY });
    },
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto sm:max-w-xl" aria-describedby={undefined}>
        <DialogHeader>
          <DialogTitle>{unit ? `Editar ${unit.name}` : "Nova unidade"}</DialogTitle>
        </DialogHeader>
        <form
          method="post"
          className="grid gap-4 sm:grid-cols-6"
          onSubmit={(event) => {
            event.preventDefault();
            mutation.mutate(new FormData(event.currentTarget));
          }}
        >
          {mutation.isError && (
            <div className="sm:col-span-6">
              <FormError error={mutation.error} />
            </div>
          )}
          <TextField
            className="sm:col-span-4"
            label="Nome"
            name="name"
            defaultValue={unit?.name}
            maxLength={120}
            required
            error={mutation.error}
          />
          <TextField
            className="sm:col-span-2"
            label="Telefone"
            name="phone"
            type="tel"
            defaultValue={unit?.phone}
            maxLength={20}
            error={mutation.error}
          />
          <div className="sm:col-span-6">
            <Label htmlFor={`${id}-zone`} className="mb-1.5">
              Fuso horário
            </Label>
            <Select value={timeZone} onValueChange={setTimeZone}>
              <SelectTrigger id={`${id}-zone`} className="w-full">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                {Object.entries(zones).map(([zone, label]) => (
                  <SelectItem key={zone} value={zone}>
                    {label}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
          </div>
          <TextField
            className="sm:col-span-2"
            label="CEP"
            name="address.postalCode"
            inputMode="numeric"
            defaultValue={unit?.address?.postalCode}
            maxLength={9}
            error={mutation.error}
          />
          <TextField
            className="sm:col-span-4"
            label="Rua"
            name="address.street"
            defaultValue={unit?.address?.street}
            maxLength={200}
            error={mutation.error}
          />
          <TextField
            className="sm:col-span-2"
            label="Número"
            name="address.number"
            defaultValue={unit?.address?.number}
            maxLength={20}
            error={mutation.error}
          />
          <TextField
            className="sm:col-span-4"
            label="Complemento"
            name="address.complement"
            defaultValue={unit?.address?.complement}
            maxLength={100}
            error={mutation.error}
          />
          <TextField
            className="sm:col-span-2"
            label="Bairro"
            name="address.district"
            defaultValue={unit?.address?.district}
            maxLength={100}
            error={mutation.error}
          />
          <TextField
            className="sm:col-span-2"
            label="Cidade"
            name="address.city"
            defaultValue={unit?.address?.city}
            maxLength={100}
            error={mutation.error}
          />
          <div className="sm:col-span-2">
            <Label htmlFor={`${id}-state`} className="mb-1.5">
              Estado
            </Label>
            <Select value={state} onValueChange={setState}>
              <SelectTrigger id={`${id}-state`} className="w-full">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value={NO_STATE}>Não informado</SelectItem>
                {STATES.map((code) => (
                  <SelectItem key={code} value={code}>
                    {code}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
          </div>
          <DialogFooter className="sm:col-span-6">
            <Button type="button" variant="outline" onClick={onClose}>
              Cancelar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              {unit ? "Salvar unidade" : "Criar unidade"}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
