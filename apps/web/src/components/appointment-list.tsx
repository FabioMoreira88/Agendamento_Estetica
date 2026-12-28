import type { Appointment } from "@agendamento-estetica/api-client";
import Link from "next/link";
import { StatusBadge } from "@/components/status-badge";
import { Badge } from "@/components/ui/badge";
import { formatPlainDate, formatTime } from "@/lib/format";
import { cn } from "@/lib/utils";

/** Uma linha por atendimento, que abre os detalhes. */
export function AppointmentList({
  appointments,
  showDate,
  showClient = true,
  showUnit,
}: {
  appointments: Appointment[];
  showDate?: boolean;
  showClient?: boolean;
  showUnit?: boolean;
}) {
  return (
    <ul className="divide-y rounded-lg border bg-card">
      {appointments.map((appointment) => {
        const closed = appointment.status === "CANCELLED" || appointment.status === "NO_SHOW";
        const services = appointment.items.map(({ service, professional }) => `${service.name} com ${professional.name}`);
        return (
          <li key={appointment.id}>
            <Link
              href={`/agenda/${appointment.id}`}
              className="flex flex-wrap items-start gap-x-6 gap-y-1 p-4 outline-none hover:bg-accent/60 focus-visible:ring-[3px] focus-visible:ring-ring/50"
            >
              <span className={cn("w-32 shrink-0 font-medium whitespace-nowrap tabular-nums", closed && "text-muted-foreground")}>
                {showDate && <span className="block">{formatPlainDate(appointment.startsAt.slice(0, 10))}</span>}
                {formatTime(appointment.startsAt)} às {formatTime(appointment.endsAt)}
              </span>
              <span className="min-w-48 grow basis-0">
                {showClient && <span className="block font-medium">{appointment.client.name}</span>}
                {services.map((service, index) => (
                  <span key={index} className={cn("block text-sm", showClient && "text-muted-foreground")}>
                    {service}
                  </span>
                ))}
                {showUnit && <span className="block text-sm text-muted-foreground">{appointment.unit.name}</span>}
              </span>
              <span className="flex flex-wrap gap-2">
                {appointment.requestedAt && <Badge>Pedido do aplicativo</Badge>}
                <StatusBadge status={appointment.status} />
              </span>
            </Link>
          </li>
        );
      })}
    </ul>
  );
}
