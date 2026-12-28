"use client";

import { getSale, type Payment, type SaleDetails } from "@agendamento-estetica/api-client";
import { useQuery } from "@tanstack/react-query";
import { BadgePercent, CalendarDays, HandCoins, Layers, Printer } from "lucide-react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { useState } from "react";
import { BackLink } from "@/components/back-link";
import { LoadError, PageHeader, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { SaleStatusBadge } from "@/components/status-badge";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { canInUnit } from "@/lib/access";
import { formatInstant, formatMoney } from "@/lib/format";
import { describePayment } from "@/lib/sales";
import { cn } from "@/lib/utils";
import { DiscountDialog } from "./discount-dialog";
import { PaymentDialog } from "./payment-dialog";
import { RefundDialog } from "./refund-dialog";

export default function SalePage() {
  const { id } = useParams<{ id: string }>();
  return (
    <RequirePermission permission="sale:read">
      <BackLink href="/contas">Contas e pagamentos</BackLink>
      <Details id={id} />
    </RequirePermission>
  );
}

function Details({ id }: { id: string }) {
  const details = useQuery({
    queryKey: ["sales", id],
    queryFn: async () => (await getSale({ path: { id }, throwOnError: true })).data,
  });
  if (details.isError) return <LoadError error={details.error} onRetry={() => details.refetch()} />;
  if (!details.data) return <Skeleton className="h-64 w-full" />;
  return <Content details={details.data} />;
}

function Content({ details }: { details: SaleDetails }) {
  const { profile } = useSession();
  const { sale, items, payments, discountReason } = details;
  const [open, setOpen] = useState<"payment" | "discount" | Payment>();
  const close = () => setOpen(undefined);
  const { timeZone } = sale.unit;
  const refunds = canInUnit(profile, "payment:refund", sale.unit.id);

  return (
    <>
      <PageHeader
        title={sale.client.name}
        description={`Conta ${sale.packageId ? "do pacote vendido em" : "de"} ${formatInstant(sale.openedAt, timeZone)}, em ${sale.unit.name}`}
      >
        <SaleStatusBadge status={sale.status} />
      </PageHeader>
      <div className="mb-6 flex flex-wrap gap-2">
        {sale.balance > 0 && canInUnit(profile, "payment:register", sale.unit.id) && (
          <Button onClick={() => setOpen("payment")}>
            <HandCoins /> Registrar pagamento
          </Button>
        )}
        {sale.cancelled === 0 && canInUnit(profile, "sale:discount", sale.unit.id) && (
          <Button variant="outline" onClick={() => setOpen("discount")}>
            <BadgePercent /> {sale.discount > 0 ? "Mudar desconto" : "Dar desconto"}
          </Button>
        )}
        {sale.paid > 0 && (
          <Button variant="outline" asChild>
            <Link href={`/contas/${sale.id}/recibo`}>
              <Printer /> Recibo
            </Link>
          </Button>
        )}
        {sale.packageId && canInUnit(profile, "package:sell", sale.unit.id) && (
          <Button variant="outline" asChild>
            <Link href={`/pacotes/${sale.packageId}`}>
              <Layers /> Ver pacote
            </Link>
          </Button>
        )}
        {sale.appointmentId && canInUnit(profile, "appointment:read", sale.unit.id) && (
          <Button variant="outline" asChild>
            <Link href={`/agenda/${sale.appointmentId}`}>
              <CalendarDays /> Ver atendimento
            </Link>
          </Button>
        )}
      </div>
      <div className="grid grid-cols-1 items-start gap-6 lg:grid-cols-2">
        <section aria-labelledby="servicos" className="rounded-lg border bg-card p-6">
          <h2 id="servicos" className="mb-4 font-semibold">
            Serviços
          </h2>
          <ul className="grid gap-4">
            {items.map((item) => (
              <li key={item.id} className="flex justify-between gap-4">
                <div>
                  <p className="font-medium">{item.description}</p>
                  {item.professionalName && (
                    <p className="text-sm text-muted-foreground">Com {item.professionalName}</p>
                  )}
                </div>
                <div className="text-right tabular-nums">
                  <p>{formatMoney(item.price)}</p>
                  {item.discount > 0 && (
                    <p className="text-sm text-muted-foreground">{formatMoney(-item.discount)}</p>
                  )}
                </div>
              </li>
            ))}
          </ul>
          <dl className="mt-4 grid gap-2 border-t pt-4">
            {(sale.discount > 0 || sale.cancelled > 0) && <Line label="Soma dos preços" value={sale.subtotal} />}
            {sale.discount > 0 && <Line label="Desconto" value={-sale.discount} />}
            {sale.cancelled > 0 && <Line label="Sessões não usadas, canceladas" value={-sale.cancelled} />}
            <Line strong label="Total" value={sale.total} />
            <Line label="Pago" value={sale.paid} />
            <Line strong label="Falta pagar" value={sale.balance} />
          </dl>
          {discountReason && (
            <p className="mt-4 text-sm break-words text-muted-foreground">Motivo do desconto: {discountReason}</p>
          )}
        </section>
        <section aria-labelledby="pagamentos" className="rounded-lg border bg-card p-6">
          <h2 id="pagamentos" className="mb-4 font-semibold">
            Pagamentos
          </h2>
          {payments.length === 0 ? (
            <p className="text-muted-foreground">Nenhum pagamento registrado.</p>
          ) : (
            <ol className="divide-y">
              {payments.map((payment) => (
                <li key={payment.id} className="grid gap-3 py-4 first:pt-0 last:pb-0">
                  <div className="flex justify-between gap-4">
                    <div className="min-w-0">
                      <p className="font-medium">{describePayment(payment)}</p>
                      <p className="text-sm text-muted-foreground tabular-nums">
                        {formatInstant(payment.receivedAt, timeZone)}, por {payment.receivedBy}
                      </p>
                      {payment.authorizationCode && (
                        <p className="text-sm break-words text-muted-foreground">Código {payment.authorizationCode}</p>
                      )}
                    </div>
                    <p className="font-medium tabular-nums">{formatMoney(payment.amount)}</p>
                  </div>
                  {payment.refunds.map((refund) => (
                    <div key={refund.id} className="flex justify-between gap-4 border-l-2 pl-3 text-sm">
                      <div className="min-w-0">
                        <p className="break-words">
                          {refund.credited ? "Virou crédito" : "Estorno"}: {refund.reason}
                        </p>
                        <p className="text-muted-foreground tabular-nums">
                          {formatInstant(refund.refundedAt, timeZone)}, por {refund.refundedBy}
                        </p>
                      </div>
                      <p className="whitespace-nowrap tabular-nums">{formatMoney(-refund.amount)}</p>
                    </div>
                  ))}
                  {refunds && payment.refundable > 0 && (
                    <Button variant="outline" size="sm" className="justify-self-start" onClick={() => setOpen(payment)}>
                      Estornar <span className="sr-only">{describePayment(payment)}</span>
                    </Button>
                  )}
                </li>
              ))}
            </ol>
          )}
        </section>
      </div>
      {open === "payment" ? (
        <PaymentDialog sale={sale} onClose={close} />
      ) : open === "discount" ? (
        <DiscountDialog details={details} onClose={close} />
      ) : (
        open && <RefundDialog sale={sale} payment={open} onClose={close} />
      )}
    </>
  );
}

function Line({ label, value, strong }: { label: string; value: number; strong?: boolean }) {
  return (
    <div className={cn("flex justify-between gap-4", strong ? "font-medium" : "text-muted-foreground")}>
      <dt>{label}</dt>
      <dd className="tabular-nums">{formatMoney(value)}</dd>
    </div>
  );
}
