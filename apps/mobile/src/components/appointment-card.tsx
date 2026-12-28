import type { OwnAppointment } from "@agendamento-estetica/api-client";
import { useRouter } from "expo-router";
import { describeStatus } from "@/lib/booking";
import { capitalize, formatMoment } from "@/lib/format";
import { Badge, Card } from "./card";
import { Text } from "./text";

export function AppointmentCard({ appointment }: { appointment: OwnAppointment }) {
  const router = useRouter();
  const status = describeStatus(appointment);
  const services = appointment.items.map(({ service }) => service.name).join(", ");
  const moment = capitalize(formatMoment(appointment.startsAt));
  return (
    <Card
      label={`${services}, ${moment}, ${status.label}`}
      onPress={() => router.push({ pathname: "/horario/[id]", params: { id: appointment.id } })}
    >
      <Badge tone={status.tone}>{status.label}</Badge>
      <Text variant="heading" accessibilityRole="none">
        {services}
      </Text>
      <Text>{moment}</Text>
      <Text variant="small" tone="muted">
        {appointment.unit.name}
      </Text>
    </Card>
  );
}
