"use client";

import { createUnit, updateUnit, type Unit } from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useId, useState } from "react";
import { toast } from "sonner";
import { AddressFields, readAddress } from "@/components/address-fields";
import { FormError, text, TextField } from "@/components/form";
import { PROFILE_KEY } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogFooter, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import { Label } from "@/components/ui/label";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { TIME_ZONES } from "@/lib/labels";

export function UnitDialog({ unit, onClose }: { unit: Unit | undefined; onClose: () => void }) {
  const queryClient = useQueryClient();
  const id = useId();
  const [timeZone, setTimeZone] = useState(unit?.timeZone ?? "America/Sao_Paulo");
  const zones = { ...(timeZone in TIME_ZONES ? {} : { [timeZone]: timeZone }), ...TIME_ZONES };

  const mutation = useMutation({
    mutationFn: async (form: FormData) => {
      const optional = (name: string) => text(form, name) || undefined;
      const body = {
        name: text(form, "name"),
        timeZone,
        address: readAddress(form),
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
          <AddressFields address={unit?.address} error={mutation.error} />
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
