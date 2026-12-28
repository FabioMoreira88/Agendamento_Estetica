import { listDeposits, type Appointment } from "@agendamento-estetica/api-client";
import { useQuery } from "@tanstack/react-query";
import { useSession } from "@/components/session-provider";
import { canInUnit } from "@/lib/access";

/** Os sinais do agendamento, para quem pode ver pagamentos. */
export function useDeposits(appointment: Appointment) {
  const { profile } = useSession();
  return useQuery({
    // A situação faz parte da chave porque cancelar ou chegar muda o destino do sinal.
    queryKey: ["deposits", appointment.id, appointment.status, appointment.startsAt],
    queryFn: async () =>
      (await listDeposits({ query: { appointmentId: appointment.id }, throwOnError: true })).data,
    enabled: canInUnit(profile, "sale:read", appointment.unit.id),
  });
}
