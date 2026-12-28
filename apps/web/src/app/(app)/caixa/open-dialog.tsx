"use client";

import { listCashSessions, openCashSession, type UnitSummary } from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { toast } from "sonner";
import { FormError, SelectField, text, TextField } from "@/components/form";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { formatInstant, formatMoney, MONEY_INPUT, parseMoney } from "@/lib/format";

export function OpenDialog({
  units,
  defaultUnitId,
  onClose,
}: {
  units: Pick<UnitSummary, "id" | "name">[];
  defaultUnitId?: string;
  onClose: () => void;
}) {
  const router = useRouter();
  const queryClient = useQueryClient();
  const initial = units.length === 1 ? units[0]?.id : units.find(({ id }) => id === defaultUnitId)?.id;
  const [unitId, setUnitId] = useState(initial);
  const previous = useQuery({
    queryKey: ["cash", "last", unitId],
    queryFn: async () =>
      (await listCashSessions({ query: { unitId, open: false, size: 1 }, throwOnError: true })).data,
    enabled: !!unitId,
  });
  const last = previous.data?.items[0];
  const mutation = useMutation({
    mutationFn: (form: FormData) =>
      openCashSession({
        body: { unitId: text(form, "unitId"), openingAmount: parseMoney(text(form, "openingAmount")) ?? 0 },
        throwOnError: true,
      }),
    onSuccess: ({ data }) => {
      toast.success("Caixa aberto");
      router.push(`/caixa/${data.session.id}`);
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["cash"] }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>Abrir caixa</DialogTitle>
          <DialogDescription>Conte o dinheiro que já está no caixa para servir de troco.</DialogDescription>
        </DialogHeader>
        <form
          method="post"
          autoComplete="off"
          className="grid gap-4"
          onSubmit={(event) => {
            event.preventDefault();
            mutation.mutate(new FormData(event.currentTarget));
          }}
        >
          <SelectField
            label="Unidade"
            name="unitId"
            placeholder="Escolha"
            required
            defaultValue={initial}
            onValueChange={setUnitId}
            options={units.map(({ id, name }) => ({ value: id, label: name }))}
            error={mutation.error}
          />
          <TextField
            label="Troco inicial em reais"
            name="openingAmount"
            hint={
              last?.closedAt && last.countedAmount !== undefined
                ? `No último fechamento, em ${formatInstant(last.closedAt, last.unit.timeZone)}, foram contados ${formatMoney(last.countedAmount)}.`
                : undefined
            }
            {...MONEY_INPUT}
            required
            error={mutation.error}
          />
          <FormError error={mutation.error} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Voltar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              Abrir
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
