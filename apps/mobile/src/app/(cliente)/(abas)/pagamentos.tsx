import type { OwnPayment, OwnSale } from "@agendamento-estetica/api-client";
import { useInfiniteQuery, useQuery } from "@tanstack/react-query";
import { Badge, Card, Row } from "@/components/card";
import { Loaded } from "@/components/feedback";
import { More } from "@/components/more";
import { Hero } from "@/components/hero";
import { Screen } from "@/components/screen";
import { Text } from "@/components/text";
import type { Tone } from "@/lib/booking";
import { formatInstantDay, formatMoney } from "@/lib/format";
import { balanceQuery, salesQuery } from "@/lib/own-data";

const STATUS: Record<OwnSale["status"], { label: string; tone: Tone }> = {
  DUE: { label: "A pagar", tone: "waiting" },
  PARTIAL: { label: "Pago em parte", tone: "waiting" },
  PAID: { label: "Pago", tone: "good" },
};

const METHODS: Record<OwnPayment["method"], string> = {
  CASH: "Dinheiro",
  PIX: "Pix",
  DEBIT_CARD: "Cartão de débito",
  CREDIT_CARD: "Cartão de crédito",
  BANK_TRANSFER: "Transferência",
  PAYMENT_LINK: "Link de pagamento",
  DEPOSIT: "Sinal",
  CLIENT_CREDIT: "Seu crédito",
};

export default function PaymentsScreen() {
  const balance = useQuery(balanceQuery);
  const sales = useInfiniteQuery(salesQuery);
  return (
    <Screen
      top
      refreshing={balance.isRefetching || sales.isRefetching}
      onRefresh={() => {
        balance.refetch();
        sales.refetch();
      }}
    >
      <Hero art="money" title="Pagamentos" subtitle="O que você já pagou e o que falta" />
      <Loaded query={balance}>
        {({ due, credit, deposits }) => (
          <Card>
            <Row strong label="A pagar" value={formatMoney(due)} />
            <Row label="Seu crédito" value={formatMoney(credit)} />
            <Row
              label="Sinais guardados"
              value={formatMoney(deposits.reduce((total, { amount }) => total + amount, 0))}
            />
            <Text variant="small" tone="muted">
              Os pagamentos são feitos na recepção.
            </Text>
          </Card>
        )}
      </Loaded>
      <Text variant="heading">Suas contas</Text>
      <Loaded query={sales}>
        {({ pages }) => {
          const list = pages.flatMap(({ items }) => items);
          return list.length === 0 ? (
            <Text tone="muted">Nenhuma conta até agora.</Text>
          ) : (
            list.map((sale) => <SaleCard key={sale.id} sale={sale} />)
          );
        }}
      </Loaded>
      <More query={sales} />
    </Screen>
  );
}

function SaleCard({ sale }: { sale: OwnSale }) {
  const { label, tone } = STATUS[sale.status];
  const { timeZone } = sale.unit;
  return (
    <Card>
      <Badge tone={tone}>{label}</Badge>
      <Text variant="strong">{sale.items.join(", ")}</Text>
      <Text variant="small" tone="muted">
        {formatInstantDay(sale.openedAt, timeZone)}, {sale.unit.name}
      </Text>
      {sale.discount > 0 && <Row label="Desconto" value={formatMoney(sale.discount)} />}
      <Row strong label="Total" value={formatMoney(sale.total)} />
      {sale.payments.map(({ method, amount, installments, refunded, receivedAt }, index) => (
        <Row
          key={index}
          label={`${METHODS[method]}${installments > 1 ? ` em ${installments}x` : ""}, ${formatInstantDay(receivedAt, timeZone)}${refunded > 0 ? `, devolvido ${formatMoney(refunded)}` : ""}`}
          value={formatMoney(amount)}
        />
      ))}
      {sale.balance > 0 && <Row strong label="Falta pagar" value={formatMoney(sale.balance)} />}
    </Card>
  );
}
