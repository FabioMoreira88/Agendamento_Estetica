"use client";

import { getSale, type SaleDetails } from "@agendamento-estetica/api-client";
import { useQuery } from "@tanstack/react-query";
import { Printer } from "lucide-react";
import { useParams } from "next/navigation";
import { BackLink } from "@/components/back-link";
import { LoadError, PageHeader, RequirePermission } from "@/components/page";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { formatInstant, formatMoney } from "@/lib/format";
import { describePayment } from "@/lib/sales";

export default function ReceiptPage() {
  const { id } = useParams<{ id: string }>();
  return (
    <RequirePermission permission="sale:read">
      <div className="print:hidden">
        <BackLink href={`/contas/${id}`}>Conta</BackLink>
      </div>
      <Loader id={id} />
    </RequirePermission>
  );
}

function Loader({ id }: { id: string }) {
  const details = useQuery({
    queryKey: ["sales", id],
    queryFn: async () => (await getSale({ path: { id }, throwOnError: true })).data,
  });
  if (details.isError) return <LoadError error={details.error} onRetry={() => details.refetch()} />;
  if (!details.data) return <Skeleton className="h-64 w-full" />;
  return <Receipt details={details.data} />;
}

function Receipt({ details: { sale, items, payments } }: { details: SaleDetails }) {
  const { timeZone, name } = sale.unit;
  return (
    <>
      <PageHeader title="Recibo" description={name}>
        <Button className="print:hidden" onClick={() => window.print()}>
          <Printer /> Imprimir ou salvar em PDF
        </Button>
      </PageHeader>
      <article className="grid max-w-xl gap-6 rounded-lg border bg-card p-6 print:max-w-none print:border-0 print:p-0">
        <p>
          Recebemos de <strong>{sale.client.name}</strong> o valor de{" "}
          <strong className="tabular-nums">{formatMoney(sale.paid)}</strong> pelos serviços abaixo.
        </p>
        <Rows
          title="Serviços"
          rows={[
            ...items.map((item) => ({ key: item.id, label: item.description, value: item.total })),
            ...(sale.cancelled > 0
              ? [{ key: "cancelled", label: "Sessões não usadas, canceladas", value: -sale.cancelled }]
              : []),
          ]}
          total={{ label: "Total", value: sale.total }}
        />
        <Rows
          title="Pagamentos"
          rows={payments.flatMap((payment) => [
            {
              key: payment.id,
              label: `${describePayment(payment)}, ${formatInstant(payment.receivedAt, timeZone)}`,
              value: payment.amount,
            },
            ...payment.refunds.map((refund) => ({
              key: refund.id,
              label: `${refund.credited ? "Crédito do cliente" : "Estorno"}, ${formatInstant(refund.refundedAt, timeZone)}`,
              value: -refund.amount,
            })),
          ])}
          total={{ label: "Pago", value: sale.paid }}
        />
        {sale.balance > 0 && <p className="font-medium">Falta pagar {formatMoney(sale.balance)}.</p>}
        <p className="text-sm text-muted-foreground">
          {sale.packageId ? "Pacote vendido em" : "Atendimento de"} {formatInstant(sale.openedAt, timeZone)}. Este recibo não substitui a nota fiscal.
        </p>
      </article>
    </>
  );
}

type Row = { label: string; value: number };

function Rows({ title, rows, total }: { title: string; rows: (Row & { key: string })[]; total: Row }) {
  return (
    <section>
      <h2 className="mb-2 font-semibold">{title}</h2>
      <dl className="grid gap-2">
        {rows.map(({ key, label, value }) => (
          <div key={key} className="flex justify-between gap-4">
            <dt>{label}</dt>
            <dd className="whitespace-nowrap tabular-nums">{formatMoney(value)}</dd>
          </div>
        ))}
        <div className="flex justify-between gap-4 border-t pt-2 font-medium">
          <dt>{total.label}</dt>
          <dd className="tabular-nums">{formatMoney(total.value)}</dd>
        </div>
      </dl>
    </section>
  );
}
