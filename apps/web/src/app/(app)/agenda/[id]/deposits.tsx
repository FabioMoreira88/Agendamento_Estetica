"use client";

import { creditDeposit, type Appointment, type Deposit } from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { HandCoins } from "lucide-react";
import { useState } from "react";
import { toast } from "sonner";
import { FormError, text, TextAreaField } from "@/components/form";
import { LoadError } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Badge } from "@/components/ui/badge";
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
import { formatInstant, formatMoney } from "@/lib/format";
import { DEPOSIT_STATUS_LABELS } from "@/lib/labels";
import { describePayment } from "@/lib/sales";
import { DepositDialog } from "./deposit-dialog";
import { useDeposits } from "./use-deposits";

export function Deposits({ appointment }: { appointment: Appointment }) {
  const { profile } = useSession();
  const { id: unitId, timeZone } = appointment.unit;
  const deposits = useDeposits(appointment);
  const [open, setOpen] = useState<"new" | Deposit>();
  const receives =
    (appointment.status === "PENDING" || appointment.status === "CONFIRMED") &&
    canInUnit(profile, "payment:register", unitId);
  const credits = canInUnit(profile, "payment:refund", unitId);
  if (deposits.data?.length === 0 && !receives) return null;

  return (
    <section aria-labelledby="sinal" className="rounded-lg border bg-card p-6 lg:col-span-2">
      <div className="mb-4 flex items-center justify-between gap-4">
        <h2 id="sinal" className="font-semibold">
          Sinal
        </h2>
        {receives && (
          <Button variant="outline" size="sm" onClick={() => setOpen("new")}>
            <HandCoins /> Receber sinal
          </Button>
        )}
      </div>
      {deposits.isError ? (
        <LoadError error={deposits.error} onRetry={() => deposits.refetch()} />
      ) : !deposits.data ? (
        <Skeleton className="h-12 w-full" />
      ) : deposits.data.length === 0 ? (
        <p className="text-muted-foreground">Nenhum sinal recebido.</p>
      ) : (
        <ul className="divide-y">
          {deposits.data.map((deposit) => (
            <li key={deposit.id} className="flex flex-wrap items-start justify-between gap-x-6 gap-y-3 py-4 first:pt-0 last:pb-0">
              <div className="min-w-0">
                <p className="font-medium tabular-nums">
                  {formatMoney(deposit.amount)} em {describePayment(deposit)}
                </p>
                <p className="text-sm text-muted-foreground tabular-nums">
                  {formatInstant(deposit.receivedAt, timeZone)}, por {deposit.receivedBy}
                </p>
                {deposit.status === "HELD" && (
                  <p className="text-sm text-muted-foreground tabular-nums">
                    {deposit.cancellable
                      ? `O cliente pode cancelar sem perder o sinal até ${formatInstant(deposit.cancellableUntil, timeZone)}`
                      : "O prazo para o cliente cancelar sem perder o sinal já passou"}
                  </p>
                )}
                {deposit.settleReason && (
                  <p className="text-sm break-words text-muted-foreground">Motivo: {deposit.settleReason}</p>
                )}
              </div>
              <div className="flex flex-wrap items-center gap-3">
                <Badge variant={deposit.status === "KEPT" ? "destructive" : "secondary"}>
                  {DEPOSIT_STATUS_LABELS[deposit.status]}
                </Badge>
                {credits && (deposit.status === "HELD" || deposit.status === "KEPT") && (
                  <Button variant="outline" size="sm" onClick={() => setOpen(deposit)}>
                    Transformar em crédito
                  </Button>
                )}
              </div>
            </li>
          ))}
        </ul>
      )}
      {open === "new" ? (
        <DepositDialog appointment={appointment} onClose={() => setOpen(undefined)} />
      ) : (
        open && <CreditDialog deposit={open} onClose={() => setOpen(undefined)} />
      )}
    </section>
  );
}

function CreditDialog({ deposit, onClose }: { deposit: Deposit; onClose: () => void }) {
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: (form: FormData) =>
      creditDeposit({ path: { id: deposit.id }, body: { reason: text(form, "reason") }, throwOnError: true }),
    onSuccess: () => {
      toast.success("O sinal virou crédito do cliente");
      onClose();
    },
    onSettled: () => {
      void queryClient.invalidateQueries({ queryKey: ["credit"] });
      return queryClient.invalidateQueries({ queryKey: ["deposits"] });
    },
  });
  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>Transformar {formatMoney(deposit.amount)} em crédito?</DialogTitle>
          <DialogDescription>
            Use para abrir uma exceção à regra ou corrigir um registro. O cliente pode usar o crédito em outro
            atendimento ou receber o valor de volta, no cadastro dele.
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
          <TextAreaField
            label="Motivo"
            name="reason"
            hint="Fica no histórico do sinal. Não escreva dados de saúde."
            maxLength={300}
            required
            error={mutation.error}
          />
          <FormError error={mutation.error} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Voltar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              Transformar em crédito
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
