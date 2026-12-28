"use client";

import { getPackageCoverage, type Appointment } from "@agendamento-estetica/api-client";
import { useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { formatMoney, formatPlainDate } from "@/lib/format";

/** O que o cliente já comprou em um pacote e, por isso, não paga de novo. */
export function Coverage({ appointment }: { appointment: Appointment }) {
  const coverage = useQuery({
    queryKey: ["packages", "coverage", appointment.id, appointment.status],
    queryFn: async () =>
      (await getPackageCoverage({ query: { appointmentId: appointment.id }, throwOnError: true })).data,
    staleTime: 0,
  });
  if (!coverage.data?.length) return null;
  return (
    <div className="mt-4 rounded-md bg-muted p-3 text-sm">
      <p className="font-medium">
        {coverage.data[0]?.used ? "Sessões de pacote usadas" : "Na chegada, vai usar sessões de pacote"}
      </p>
      <ul className="mt-1 grid gap-1">
        {coverage.data.map((session) => (
          <li key={`${session.packageId}-${session.serviceId}-${session.number}`}>
            {appointment.items.find(({ service }) => service.id === session.serviceId)?.service.name}: sessão{" "}
            {session.number} de {session.sessions} do pacote{" "}
            <Link href={`/pacotes/${session.packageId}`} className="underline underline-offset-4">
              {session.packageName}
            </Link>
            , com validade até {formatPlainDate(session.expiresOn)}
            {session.packageBalance > 0 && `. Falta pagar ${formatMoney(session.packageBalance)} do pacote`}
          </li>
        ))}
      </ul>
    </div>
  );
}
