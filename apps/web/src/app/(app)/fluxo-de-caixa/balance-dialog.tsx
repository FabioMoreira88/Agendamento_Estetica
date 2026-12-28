"use client";

import { changeOpeningBalance, listOpeningBalances } from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { toast } from "sonner";
import { FormError, SelectField, text, TextField } from "@/components/form";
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
import { todayIn } from "@/lib/card";
import { MONEY_INPUT, MONEY_PATTERN, parseMoney, toMoneyInput } from "@/lib/format";

/** A conta pode estar no vermelho, então aqui o valor aceita sinal. */
function parseSigned(value: string): number {
  const amount = parseMoney(value.replace("-", "")) ?? 0;
  return value.startsWith("-") ? -amount : amount;
}

export function BalanceDialog({ onClose }: { onClose: () => void }) {
  const { unit } = useSession();
  const queryClient = useQueryClient();
  const [chosen, setChosen] = useState(unit?.id);
  const balances = useQuery({
    queryKey: ["cash-flow", "opening-balances"],
    queryFn: async () => (await listOpeningBalances({ throwOnError: true })).data,
  });
  const current =
    balances.data?.find((balance) => balance.unit.id === chosen) ??
    (balances.data?.length === 1 ? balances.data[0] : undefined);
  const today = todayIn(current?.unit.timeZone ?? "America/Sao_Paulo");
  const mutation = useMutation({
    mutationFn: (form: FormData) =>
      changeOpeningBalance({
        path: { unitId: text(form, "unitId") },
        body: { amount: parseSigned(text(form, "amount")), asOf: text(form, "asOf") },
        throwOnError: true,
      }),
    onSuccess: () => {
      toast.success("Saldo inicial salvo");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["cash-flow"] }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>Saldo inicial</DialogTitle>
          <DialogDescription>
            Some o que havia nas contas do banco e no caixa no começo de um dia. O saldo dos outros dias é calculado a
            partir dele.
          </DialogDescription>
        </DialogHeader>
        {balances.isError ? (
          <LoadError error={balances.error} onRetry={() => balances.refetch()} />
        ) : !balances.data ? (
          <Skeleton className="h-56 w-full" />
        ) : (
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
            defaultValue={current?.unit.id}
            onValueChange={setChosen}
            required
            options={balances.data.map(({ unit: { id, name } }) => ({ value: id, label: name }))}
            error={mutation.error}
          />
          <div key={current?.unit.id} className="grid items-start gap-4 sm:grid-cols-2">
            <TextField
              label="Saldo em reais"
              name="amount"
              {...MONEY_INPUT}
              inputMode="text"
              pattern={`-?(${MONEY_PATTERN})`}
              hint="Com o sinal de menos se estava negativo."
              defaultValue={toMoneyInput(current?.amount)}
              required
              error={mutation.error}
            />
            <TextField
              label="No começo do dia"
              name="asOf"
              type="date"
              max={today}
              defaultValue={current?.asOf ?? today}
              required
              error={mutation.error}
            />
          </div>
          <FormError error={mutation.error} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Voltar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              Salvar saldo
            </Button>
          </DialogFooter>
        </form>
        )}
      </DialogContent>
    </Dialog>
  );
}
