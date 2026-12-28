"use client";

import { getClientPackage, type ClientPackageDetails } from "@agendamento-estetica/api-client";
import { useQuery } from "@tanstack/react-query";
import { ReceiptText, RefreshCw } from "lucide-react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { useState } from "react";
import { BackLink } from "@/components/back-link";
import { LoadError, PageHeader, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { PackageStatusBadge } from "@/components/status-badge";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { can, canInUnit } from "@/lib/access";
import { formatInstant, formatMoney, formatPlainDate } from "@/lib/format";
import { SellDialog } from "../sell-dialog";
import { CancelDialog } from "./cancel-dialog";
import { ExtendDialog } from "./extend-dialog";

export default function PackagePage() {
  const { id } = useParams<{ id: string }>();
  return (
    <RequirePermission permission="package:sell">
      <BackLink href="/pacotes">Pacotes</BackLink>
      <Details id={id} />
    </RequirePermission>
  );
}

function Details({ id }: { id: string }) {
  const details = useQuery({
    queryKey: ["packages", "details", id],
    queryFn: async () => (await getClientPackage({ path: { id }, throwOnError: true })).data,
    // Muda com as chegadas e os pagamentos, que ficam em outras telas.
    staleTime: 0,
  });
  if (details.isError) return <LoadError error={details.error} onRetry={() => details.refetch()} />;
  if (!details.data) return <Skeleton className="h-64 w-full" />;
  return <Content details={details.data} />;
}

function Content({ details }: { details: ClientPackageDetails }) {
  const { profile } = useSession();
  const [open, setOpen] = useState<"extend" | "cancel" | "renew">();
  const { clientPackage: sold, sessions, extensions, cancellation, cancellationPreview } = details;
  const { timeZone } = sold.unit;
  const changes = cancellationPreview && canInUnit(profile, "package:manage", sold.unit.id);
  const close = () => setOpen(undefined);

  return (
    <>
      <PageHeader
        title={sold.name}
        description={`Vendido em ${formatPlainDate(sold.soldOn)} por ${details.soldBy}, em ${sold.unit.name}`}
      >
        <PackageStatusBadge status={sold.status} />
      </PageHeader>
      <div className="mb-6 flex flex-wrap gap-2">
        {canInUnit(profile, "sale:read", sold.unit.id) && (
          <Button variant={sold.balance > 0 ? "default" : "outline"} asChild>
            <Link href={`/contas/${sold.saleId}`}>
              <ReceiptText /> {sold.balance > 0 ? "Receber pagamento" : "Ver conta"}
            </Link>
          </Button>
        )}
        {sold.status !== "CANCELLED" && (
          <Button variant="outline" onClick={() => setOpen("renew")}>
            <RefreshCw /> Renovar
          </Button>
        )}
        {changes && (
          <>
            <Button variant="outline" onClick={() => setOpen("extend")}>
              Prorrogar
            </Button>
            <Button variant="outline" onClick={() => setOpen("cancel")}>
              Cancelar pacote
            </Button>
          </>
        )}
      </div>
      <div className="grid grid-cols-1 items-start gap-6 lg:grid-cols-2">
        <section aria-labelledby="resumo" className="rounded-lg border bg-card p-6">
          <h2 id="resumo" className="mb-4 font-semibold">
            Resumo
          </h2>
          <dl className="grid gap-4 sm:grid-cols-2">
            <Fact label="Cliente">
              {can(profile, "client:read") ? (
                <Link href={`/clientes/${sold.client.id}`} className="underline underline-offset-4">
                  {sold.client.name}
                </Link>
              ) : (
                sold.client.name
              )}
            </Fact>
            <Fact label="Validade">{formatPlainDate(sold.expiresOn)}</Fact>
            <Fact label="Total">{formatMoney(sold.total)}</Fact>
            <Fact label="Falta pagar">{formatMoney(sold.balance)}</Fact>
          </dl>
          {cancellation && (
            <p className="mt-4 border-t pt-4 text-sm break-words">
              Cancelado por {cancellation.cancelledBy} em {formatInstant(cancellation.cancelledAt, timeZone)}:{" "}
              {cancellation.reason}
            </p>
          )}
          {extensions.map((extension) => (
            <p key={extension.extendedAt} className="mt-4 border-t pt-4 text-sm break-words">
              Prorrogado de {formatPlainDate(extension.from)} para {formatPlainDate(extension.to)} por{" "}
              {extension.extendedBy}: {extension.reason}
            </p>
          ))}
        </section>
        <section aria-labelledby="sessoes" className="rounded-lg border bg-card p-6">
          <h2 id="sessoes" className="mb-4 font-semibold">
            Sessões
          </h2>
          <ul className="grid gap-4">
            {sold.items.map((item) => (
              <li key={item.serviceId}>
                <div className="flex justify-between gap-4">
                  <p className="font-medium break-words">{item.description}</p>
                  <p className="whitespace-nowrap tabular-nums">
                    {item.used} de {item.sessions} usadas
                  </p>
                </div>
                <div
                  aria-hidden
                  className="mt-2 h-2 overflow-hidden rounded-full bg-muted"
                >
                  <div className="h-full bg-primary" style={{ width: `${(item.used / item.sessions) * 100}%` }} />
                </div>
              </li>
            ))}
          </ul>
          {sessions.length > 0 && (
            <ol className="mt-6 divide-y border-t">
              {sessions.map((session) => (
                <li key={session.id} className="flex justify-between gap-4 py-3 last:pb-0">
                  <div className="min-w-0">
                    <p className="break-words">
                      {session.description}, sessão {session.number}
                    </p>
                    <p className="text-sm text-muted-foreground tabular-nums">
                      <Visit appointmentId={session.appointmentId}>{formatPlainDate(session.usedOn)}</Visit>, com{" "}
                      {session.professionalName}, em {session.unitName}
                    </p>
                  </div>
                  <p className="tabular-nums">{formatMoney(session.value)}</p>
                </li>
              ))}
            </ol>
          )}
        </section>
      </div>
      {open === "extend" && <ExtendDialog sold={sold} onClose={close} />}
      {open === "renew" && <SellDialog clientId={sold.client.id} templateId={sold.templateId} onClose={close} />}
      {open === "cancel" && cancellationPreview && (
        <CancelDialog sold={sold} preview={cancellationPreview} onClose={close} />
      )}
    </>
  );
}

function Visit({ appointmentId, children }: { appointmentId: string; children: React.ReactNode }) {
  const { profile } = useSession();
  if (!can(profile, "appointment:read")) return children;
  return (
    <Link href={`/agenda/${appointmentId}`} className="underline underline-offset-4">
      {children}
    </Link>
  );
}

function Fact({ label, children }: { label: string; children: React.ReactNode }) {
  return (
    <div>
      <dt className="text-sm text-muted-foreground">{label}</dt>
      <dd className="break-words tabular-nums">{children}</dd>
    </div>
  );
}
