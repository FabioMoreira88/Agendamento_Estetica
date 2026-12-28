"use client";

import { getAppointment } from "@agendamento-estetica/api-client";
import { useQuery } from "@tanstack/react-query";
import { useParams, useRouter } from "next/navigation";
import { BackLink } from "@/components/back-link";
import { LoadError, PageHeader, RequirePermission } from "@/components/page";
import { Skeleton } from "@/components/ui/skeleton";
import { formatLocalDateTime } from "@/lib/format";
import { AppointmentForm } from "../../appointment-form";

export default function ReschedulePage() {
  const { id } = useParams<{ id: string }>();
  return (
    <RequirePermission permission="appointment:manage">
      <BackLink href={`/agenda/${id}`}>Agendamento</BackLink>
      <Reschedule id={id} />
    </RequirePermission>
  );
}

function Reschedule({ id }: { id: string }) {
  const router = useRouter();
  const details = useQuery({
    queryKey: ["appointments", id],
    queryFn: async () => (await getAppointment({ path: { id }, throwOnError: true })).data,
  });
  if (details.isError) return <LoadError error={details.error} onRetry={() => details.refetch()} />;
  if (!details.data) return <Skeleton className="h-64 w-full" />;
  const { appointment } = details.data;
  return (
    <>
      <PageHeader
        title={`Remarcar ${appointment.client.name}`}
        description={`Marcado em ${appointment.unit.name} para ${formatLocalDateTime(appointment.startsAt)}`}
      />
      {appointment.editable ? (
        <AppointmentForm appointment={appointment} onSaved={() => router.replace(`/agenda/${id}`)} />
      ) : (
        <p className="rounded-lg border bg-card p-6">Este agendamento não pode mais ser remarcado.</p>
      )}
    </>
  );
}
