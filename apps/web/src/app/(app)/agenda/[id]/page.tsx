"use client";

import {
  changeAppointmentStatus,
  getAppointment,
  listSales,
  listWaitlistMatches,
  type Appointment,
  type AppointmentDetails as Details,
  type AppointmentEvent,
} from "@agendamento-estetica/api-client";
import { maskPhone } from "@agendamento-estetica/masks";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { CalendarClock, Pencil } from "lucide-react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { useState } from "react";
import { toast } from "sonner";
import { BackLink } from "@/components/back-link";
import { LoadError, PageHeader, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { SaleStatusBadge, StatusBadge } from "@/components/status-badge";
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from "@/components/ui/alert-dialog";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { can, canInUnit } from "@/lib/access";
import { bookingHref } from "@/lib/appointments";
import { formatInstant, formatLocalDateTime, formatLongDate, formatMoney, formatTime } from "@/lib/format";
import { STATUS_LABELS, type AppointmentStatus } from "@/lib/labels";
import { toProblem } from "@/lib/problem";
import { CancelDialog } from "./cancel-dialog";
import { Coverage } from "./coverage";
import { Deposits } from "./deposits";
import { NotesDialog } from "./notes-dialog";

const ACTIONS: Partial<Record<AppointmentStatus, string>> = {
  CONFIRMED: "Confirmar",
  IN_PROGRESS: "Registrar chegada",
  COMPLETED: "Concluir",
  NO_SHOW: "Marcar falta",
  CANCELLED: "Cancelar agendamento",
};


export default function AppointmentPage() {
  const { id } = useParams<{ id: string }>();
  return (
    <RequirePermission permission={["appointment:read", "appointment:own"]}>
      <AppointmentDetails id={id} />
    </RequirePermission>
  );
}

function AppointmentDetails({ id }: { id: string }) {
  const details = useQuery({
    queryKey: ["appointments", id],
    queryFn: async () => (await getAppointment({ path: { id }, throwOnError: true })).data,
  });
  const day = details.data?.appointment.startsAt.slice(0, 10);
  return (
    <>
      <BackLink href={day ? `/agenda?dia=${day}` : "/agenda"}>Agenda</BackLink>
      {details.isError ? (
        <LoadError error={details.error} onRetry={() => details.refetch()} />
      ) : !details.data ? (
        <Skeleton className="h-64 w-full" />
      ) : (
        <Content details={details.data} />
      )}
    </>
  );
}

function Content({ details }: { details: Details }) {
  const { profile } = useSession();
  const { appointment, history } = details;
  const [editingNotes, setEditingNotes] = useState(false);
  const manages = canInUnit(profile, "appointment:manage", appointment.unit.id);
  const freed = appointment.status === "CANCELLED" || appointment.status === "NO_SHOW";
  const opensHealthRecord = can(profile, "health-record:manage") || (can(profile, "health-record:own") && !freed);

  return (
    <>
      <PageHeader
        title={appointment.client.name}
        description={`${formatLongDate(appointment.startsAt.slice(0, 10))}, ${formatTime(appointment.startsAt)} às ${formatTime(appointment.endsAt)}, em ${appointment.unit.name}`}
      >
        <StatusBadge status={appointment.status} />
      </PageHeader>
      {appointment.requestedAt && (
        <p className="mb-4 rounded-lg border border-primary/40 bg-primary/5 p-4">
          O cliente pediu este horário pelo aplicativo em{" "}
          {formatInstant(appointment.requestedAt, appointment.unit.timeZone)}. O horário está guardado
          {manages && ". Confirme, remarque ou cancele, e o cliente recebe um aviso"}.
        </p>
      )}
      <Actions appointment={appointment} />
      {freed && manages && <Matches appointment={appointment} />}
      <div className="grid grid-cols-1 items-start gap-6 lg:grid-cols-[3fr_2fr]">
        <section aria-labelledby="servicos" className="rounded-lg border bg-card p-6">
          <h2 id="servicos" className="mb-4 font-semibold">
            Serviços
          </h2>
          <ul className="grid gap-4">
            {appointment.items.map((item, index) => (
              <li key={index} className="flex justify-between gap-4">
                <div>
                  <p className="font-medium">{item.service.name}</p>
                  <p className="text-sm text-muted-foreground tabular-nums">
                    {formatTime(item.startsAt)} às {formatTime(item.endsAt)}
                  </p>
                  {item.resources.length > 0 && (
                    <p className="text-sm text-muted-foreground">{item.resources.join(", ")}</p>
                  )}
                  <dl className="mt-2">
                    <Detail label="Profissional responsável" value={item.professional.name} />
                  </dl>
                </div>
                <p className="tabular-nums">{formatMoney(item.price)}</p>
              </li>
            ))}
          </ul>
          <p className="mt-4 flex justify-between gap-4 border-t pt-4 font-medium">
            Total <span className="tabular-nums">{formatMoney(appointment.totalPrice)}</span>
          </p>
          {!freed && canInUnit(profile, "package:sell", appointment.unit.id) && <Coverage appointment={appointment} />}
          {canInUnit(profile, "sale:read", appointment.unit.id) && <SaleLink appointment={appointment} />}
        </section>
        <section aria-labelledby="cliente" className="rounded-lg border bg-card p-6">
          <h2 id="cliente" className="mb-4 font-semibold">
            Cliente
          </h2>
          <dl className="grid gap-4">
            {appointment.client.phone && <Detail label="Telefone" value={maskPhone(appointment.client.phone)} />}
            <Detail label="Preferências" value={details.clientPreferences} />
            <Detail label="Observações do cadastro" value={details.clientNotes} />
            <Detail label="Observações deste atendimento" value={appointment.notes} />
          </dl>
          <div className="mt-4 flex flex-wrap gap-2">
            {manages && (
              <Button variant="outline" size="sm" onClick={() => setEditingNotes(true)}>
                <Pencil /> Editar observações
              </Button>
            )}
            {opensHealthRecord && (
              <Button variant="outline" size="sm" asChild>
                <Link href={`/clientes/${appointment.client.id}/saude?atendimento=${appointment.id}`}>Ficha de saúde</Link>
              </Button>
            )}
            {can(profile, "client:read") && (
              <Button variant="outline" size="sm" asChild>
                <Link href={`/clientes/${appointment.client.id}`}>Ver cadastro</Link>
              </Button>
            )}
          </div>
        </section>
        {canInUnit(profile, "sale:read", appointment.unit.id) && <Deposits appointment={appointment} />}
        <section aria-labelledby="historico" className="rounded-lg border bg-card p-6 lg:col-span-2">
          <h2 id="historico" className="mb-4 font-semibold">
            Histórico
          </h2>
          <ol className="grid gap-3">
            {history.map((event, index) => (
              <li key={index}>
                <p>{describeEvent(event)}</p>
                <p className="text-sm text-muted-foreground">
                  {formatInstant(event.occurredAt, appointment.unit.timeZone)}
                  {event.actorName && `, por ${event.actorName}`}
                </p>
              </li>
            ))}
          </ol>
        </section>
      </div>
      {editingNotes && <NotesDialog appointment={appointment} onClose={() => setEditingNotes(false)} />}
    </>
  );
}

function describeEvent({ type, status, startsAt, reason, cancelledBy }: AppointmentEvent): string {
  if (type === "CREATED") return `Agendado para ${formatLocalDateTime(startsAt)}`;
  if (type === "RESCHEDULED") return `Alterado, com início em ${formatLocalDateTime(startsAt)}`;
  const by = cancelledBy === "CLIENT" ? " pelo cliente" : cancelledBy === "ESTABLISHMENT" ? " pelo estabelecimento" : "";
  return reason ? `${STATUS_LABELS[status]}${by}: ${reason}` : STATUS_LABELS[status];
}

function Actions({ appointment }: { appointment: Appointment }) {
  const queryClient = useQueryClient();
  const [asking, setAsking] = useState<AppointmentStatus>();
  const mutation = useMutation({
    mutationFn: (status: AppointmentStatus) =>
      changeAppointmentStatus({
        path: { id: appointment.id },
        body: { version: appointment.version, status },
        throwOnError: true,
      }),
    onSuccess: (_, status) => toast.success(`Situação: ${STATUS_LABELS[status]}`),
    onError: (error) => toast.error(toProblem(error).detail),
    onSettled: () => {
      queryClient.invalidateQueries({ queryKey: ["appointments"] });
      queryClient.invalidateQueries({ queryKey: ["packages"] });
    },
  });
  if (appointment.nextStatuses.length === 0 && !appointment.editable) return null;

  return (
    <div className="mb-6 flex flex-wrap gap-2">
      {appointment.nextStatuses.map((status) => {
        const releases = status === "CANCELLED" || status === "NO_SHOW";
        return (
          <Button
            key={status}
            variant={releases ? "outline" : "default"}
            disabled={mutation.isPending}
            onClick={() => (releases ? setAsking(status) : mutation.mutate(status))}
          >
            {ACTIONS[status]}
          </Button>
        );
      })}
      {appointment.editable && (
        <Button variant="outline" asChild>
          <Link href={`/agenda/${appointment.id}/remarcar`}>
            <CalendarClock /> Remarcar
          </Link>
        </Button>
      )}
      {asking === "CANCELLED" && <CancelDialog appointment={appointment} onClose={() => setAsking(undefined)} />}
      <AlertDialog open={asking === "NO_SHOW"} onOpenChange={(open) => !open && setAsking(undefined)}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Marcar falta de {appointment.client.name}?</AlertDialogTitle>
            <AlertDialogDescription>
              O horário fica livre, e a falta permanece no histórico. Se houver sinal, ele fica com o estabelecimento. Não é
              possível desfazer.
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>Voltar</AlertDialogCancel>
            <AlertDialogAction onClick={() => mutation.mutate("NO_SHOW")}>Marcar falta</AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  );
}

/** A conta só existe depois da chegada do cliente. */
function SaleLink({ appointment }: { appointment: Appointment }) {
  const arrived = appointment.status === "IN_PROGRESS" || appointment.status === "COMPLETED";
  const sales = useQuery({
    queryKey: ["sales", "appointment", appointment.id],
    queryFn: async () =>
      (await listSales({ query: { appointmentId: appointment.id }, throwOnError: true })).data.items,
    enabled: arrived,
  });
  const sale = sales.data?.[0];
  if (!sale) return null;
  return (
    <div className="mt-4 flex flex-wrap items-center gap-3">
      <Button variant="outline" size="sm" asChild>
        <Link href={`/contas/${sale.id}`}>{sale.balance > 0 ? "Receber pagamento" : "Ver conta"}</Link>
      </Button>
      <SaleStatusBadge status={sale.status} />
    </div>
  );
}

/** Só sugere. Quem atende combina com o cliente antes de marcar. */
function Matches({ appointment }: { appointment: Appointment }) {
  const matches = useQuery({
    queryKey: ["waitlist", "matches", appointment.id],
    queryFn: async () =>
      (await listWaitlistMatches({ query: { appointmentId: appointment.id }, throwOnError: true })).data,
  });
  if (!matches.data?.length) return null;
  return (
    <section aria-labelledby="vaga" className="mb-6 rounded-lg border bg-card p-6">
      <h2 id="vaga" className="font-semibold">
        Quem cabe nesta vaga
      </h2>
      <p className="mb-4 text-sm text-muted-foreground">Da lista de espera, por ordem de chegada.</p>
      <ul className="divide-y">
        {matches.data.map(({ entry, startsAt }) => (
          <li key={entry.id} className="flex flex-wrap items-center justify-between gap-x-6 gap-y-2 py-3">
            <div>
              <p className="font-medium">{entry.client.name}</p>
              <p className="text-sm text-muted-foreground tabular-nums">
                {[maskPhone(entry.client.phone ?? ""), entry.service.name, `cabe às ${formatTime(startsAt)}`].filter(Boolean).join(", ")}
              </p>
            </div>
            <Button size="sm" asChild>
              <Link
                href={bookingHref({
                  unitId: entry.unit.id,
                  clientId: entry.client.id,
                  serviceId: entry.service.id,
                  professionalId: entry.professional?.id,
                  startsAt,
                  waitlistEntryId: entry.id,
                })}
              >
                Agendar <span className="sr-only">{entry.client.name}</span>
              </Link>
            </Button>
          </li>
        ))}
      </ul>
    </section>
  );
}

function Detail({ label, value }: { label: string; value: string | undefined }) {
  return (
    <div>
      <dt className="text-sm text-muted-foreground">{label}</dt>
      <dd className="break-words whitespace-pre-line">{value || "Nada informado"}</dd>
    </div>
  );
}
