"use client";

import { getClientCredit, payOutClientCredit, type Client } from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { toast } from "sonner";
import { FormError, SelectField, text, TextAreaField, TextField } from "@/components/form";
import { LoadError } from "@/components/page";
import { toOptions } from "@/components/payment-fields";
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
import { formatInstant, formatMoney, MONEY_INPUT, parseMoney, toMoneyInput } from "@/lib/format";
import { CREDIT_ENTRY_LABELS, MONEY_METHODS, PAYMENT_METHOD_LABELS, type PaymentMethod } from "@/lib/labels";

export function ClientCredit({ clientId }: { clientId: Client["id"] }) {
  const { profile } = useSession();
  const [paying, setPaying] = useState(false);
  const credit = useQuery({
    queryKey: ["credit", clientId],
    queryFn: async () => (await getClientCredit({ path: { clientId }, throwOnError: true })).data,
  });
  const units = profile.units.filter(({ id }) => canInUnit(profile, "payment:refund", id));

  return (
    <section aria-labelledby="credito" className="rounded-lg border bg-card p-6 lg:col-span-2">
      <div className="mb-4 flex items-center justify-between gap-4">
        <h2 id="credito" className="font-semibold">
          Crédito
        </h2>
        {credit.data && credit.data.balance > 0 && units.length > 0 && (
          <Button variant="outline" size="sm" onClick={() => setPaying(true)}>
            Devolver
          </Button>
        )}
      </div>
      {credit.isError ? (
        <LoadError error={credit.error} onRetry={() => credit.refetch()} />
      ) : !credit.data ? (
        <Skeleton className="h-12 w-full" />
      ) : (
        <>
          <p>
            <strong className="text-lg font-semibold tabular-nums">{formatMoney(credit.data.balance)}</strong>{" "}
            <span className="text-muted-foreground">para usar em qualquer unidade</span>
          </p>
          {credit.data.entries.length > 0 && (
            <ul className="mt-4 divide-y border-t">
              {credit.data.entries.map((entry) => (
                <li key={entry.id} className="flex justify-between gap-4 py-3 last:pb-0">
                  <div className="min-w-0">
                    <p>
                      {CREDIT_ENTRY_LABELS[entry.type]}
                      {entry.method && `, ${PAYMENT_METHOD_LABELS[entry.method]}`}
                    </p>
                    <p className="text-sm text-muted-foreground tabular-nums">
                      {formatInstant(entry.occurredAt, entry.unit.timeZone)}, em {entry.unit.name}, por {entry.actorName}
                    </p>
                    {entry.reason && <p className="text-sm break-words text-muted-foreground">{entry.reason}</p>}
                  </div>
                  <p className="whitespace-nowrap tabular-nums">{formatMoney(entry.amount)}</p>
                </li>
              ))}
            </ul>
          )}
        </>
      )}
      {paying && credit.data && (
        <PayoutDialog
          clientId={clientId}
          balance={credit.data.balance}
          units={units.map(({ id, name }) => ({ value: id, label: name }))}
          onClose={() => setPaying(false)}
        />
      )}
    </section>
  );
}

function PayoutDialog({
  clientId,
  balance,
  units,
  onClose,
}: {
  clientId: string;
  balance: number;
  units: { value: string; label: string }[];
  onClose: () => void;
}) {
  const { unit } = useSession();
  const queryClient = useQueryClient();
  // O mesmo código em cada tentativa deste diálogo impede a devolução em dobro.
  const [requestId] = useState(() => crypto.randomUUID());
  const mutation = useMutation({
    mutationFn: (form: FormData) =>
      payOutClientCredit({
        path: { clientId },
        body: {
          requestId,
          unitId: text(form, "unitId"),
          method: text(form, "method") as PaymentMethod,
          amount: parseMoney(text(form, "amount")) ?? 0,
          reason: text(form, "reason"),
        },
        throwOnError: true,
      }),
    onSuccess: () => {
      toast.success("Devolução registrada");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["credit"] }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>Devolver crédito</DialogTitle>
          <DialogDescription>
            O cliente tem {formatMoney(balance)}. O sistema só registra a devolução, então entregue ou transfira o
            dinheiro. O registro não pode ser desfeito.
          </DialogDescription>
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
            label="Unidade de onde sai o dinheiro"
            name="unitId"
            placeholder="Escolha"
            required
            defaultValue={units.length === 1 ? units[0]?.value : units.find(({ value }) => value === unit?.id)?.value}
            options={units}
            error={mutation.error}
          />
          <SelectField
            label="Forma de devolução"
            name="method"
            placeholder="Escolha"
            required
            options={toOptions(MONEY_METHODS)}
            error={mutation.error}
          />
          <TextField
            label="Valor em reais"
            name="amount"
            {...MONEY_INPUT}
            defaultValue={toMoneyInput(balance)}
            required
            error={mutation.error}
          />
          <TextAreaField label="Motivo" name="reason" maxLength={300} required error={mutation.error} />
          <FormError error={mutation.error} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Voltar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              Devolver
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
