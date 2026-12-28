"use client";

import { getPayable, type PayablePayment } from "@agendamento-estetica/api-client";
import { useQuery } from "@tanstack/react-query";
import { useParams } from "next/navigation";
import { useState } from "react";
import { BackLink } from "@/components/back-link";
import { LoadError, PageHeader, RequirePermission } from "@/components/page";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { formatInstant, formatMoney, formatMonth, formatPlainDate } from "@/lib/format";
import { PAYABLE_METHOD_LABELS } from "@/lib/labels";
import { PayDialog } from "../pay-dialog";
import { PayableDialog } from "../payable-dialog";
import { PayableStatusBadge } from "../payable-status-badge";
import { CancelDialog } from "./cancel-dialog";
import { ReverseDialog } from "./reverse-dialog";

export default function PayablePage() {
  const { id } = useParams<{ id: string }>();
  return (
    <RequirePermission permission="payable:manage">
      <BackLink href="/despesas">Contas a pagar</BackLink>
      <PayableDetails id={id} />
    </RequirePermission>
  );
}

function PayableDetails({ id }: { id: string }) {
  const [open, setOpen] = useState<"pay" | "edit" | "cancel" | "reverse">();
  const query = useQuery({
    queryKey: ["payables", "details", id],
    queryFn: async () => (await getPayable({ path: { id }, throwOnError: true })).data,
  });
  if (query.isError) return <LoadError error={query.error} onRetry={() => query.refetch()} />;
  if (!query.data) return <Skeleton className="h-64 w-full" />;
  const payable = query.data;
  const close = () => setOpen(undefined);
  const facts = [
    ["Vencimento", formatPlainDate(payable.dueOn)],
    ["Mês da despesa", formatMonth(`${payable.referenceMonth}-01`)],
    ["Categoria", payable.category.name],
    ["Fornecedor", payable.supplier?.name],
    ["Repetição", payable.months > 1 && `${payable.position} de ${payable.months}`],
    ["Observações", payable.notes],
    ["Motivo do cancelamento", payable.cancellationReason],
  ].filter((fact): fact is [string, string] => Boolean(fact[1]));

  return (
    <>
      <PageHeader title={payable.description} description={payable.unit.name}>
        {payable.status === "OPEN" && (
          <div className="flex flex-wrap gap-2">
            <Button variant="outline" onClick={() => setOpen("cancel")}>
              Cancelar conta
            </Button>
            <Button variant="outline" onClick={() => setOpen("edit")}>
              Editar
            </Button>
            <Button onClick={() => setOpen("pay")}>Pagar</Button>
          </div>
        )}
        {payable.status === "PAID" && (
          <Button variant="outline" onClick={() => setOpen("reverse")}>
            Desfazer pagamento
          </Button>
        )}
      </PageHeader>
      <div className="mb-6 rounded-lg border bg-card p-6">
        <p className="flex flex-wrap items-center gap-3 text-2xl font-semibold tabular-nums">
          {formatMoney(payable.amount)} <PayableStatusBadge payable={payable} />
        </p>
        <dl className="mt-4 grid gap-4 text-sm sm:grid-cols-2">
          {facts.map(([label, value]) => (
            <div key={label}>
              <dt className="text-muted-foreground">{label}</dt>
              <dd className="break-words whitespace-pre-line">{value}</dd>
            </div>
          ))}
        </dl>
      </div>
      {payable.payments.length > 0 && (
        <section aria-labelledby="payments-title">
          <h2 id="payments-title" className="mb-3 font-semibold">
            Pagamentos
          </h2>
          <ul className="divide-y rounded-lg border bg-card">
            {payable.payments.map((payment) => (
              <PaymentRow
                key={payment.createdAt}
                payment={payment}
                billed={payable.amount}
                timeZone={payable.unit.timeZone}
              />
            ))}
          </ul>
        </section>
      )}
      {open === "pay" && <PayDialog payable={payable} onClose={close} />}
      {open === "edit" && <PayableDialog payable={payable} onClose={close} />}
      {open === "cancel" && <CancelDialog payable={payable} onClose={close} />}
      {open === "reverse" && <ReverseDialog payable={payable} onClose={close} />}
    </>
  );
}

function PaymentRow({ payment, billed, timeZone }: { payment: PayablePayment; billed: number; timeZone: string }) {
  const { reversedAt } = payment;
  return (
    <li className="flex items-start justify-between gap-6 p-4">
      <div className="min-w-0 text-sm">
        <p className="font-medium tabular-nums">
          {PAYABLE_METHOD_LABELS[payment.method]} em {formatPlainDate(payment.paidOn)}
        </p>
        <p className="text-muted-foreground tabular-nums">
          Registrado por {payment.createdBy} em {formatInstant(payment.createdAt, timeZone)}
        </p>
        {reversedAt && (
          <p className="break-words">
            Desfeito por {payment.reversedBy} em {formatInstant(reversedAt, timeZone)}: {payment.reversalReason}
          </p>
        )}
      </div>
      <div className="shrink-0 text-right tabular-nums">
        <p className={reversedAt ? "text-muted-foreground line-through" : "font-medium"}>
          {formatMoney(payment.amount)}
        </p>
        {!reversedAt && payment.amount !== billed && (
          <p className="text-sm text-muted-foreground">
            {payment.amount > billed ? "Com juros ou multa" : "Com desconto"}
          </p>
        )}
      </div>
    </li>
  );
}
