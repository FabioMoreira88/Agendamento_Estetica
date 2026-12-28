import { requestAppointment, type AvailableSlot, type OnlineService, type OnlineUnit } from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { Redirect, useRouter } from "expo-router";
import { useBookingDraft } from "@/components/booking-draft";
import { Button } from "@/components/button";
import { Card, Row } from "@/components/card";
import { FormError, Notice } from "@/components/feedback";
import { Screen } from "@/components/screen";
import { Text } from "@/components/text";
import { bookedItems } from "@/lib/booking";
import { capitalize, formatMoment, formatMoney } from "@/lib/format";
import { APPOINTMENTS_KEY } from "@/lib/own-data";

export default function ConfirmScreen() {
  const [{ unit, services, slot }] = useBookingDraft();
  if (!unit || !slot) return <Redirect href="/agendar" />;
  return <Summary unit={unit} services={services} slot={slot} />;
}

function Summary({ unit, services, slot }: { unit: OnlineUnit; services: OnlineService[]; slot: AvailableSlot }) {
  const router = useRouter();
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: async () => {
      const body = { unitId: unit.unit.id, startsAt: slot.startsAt, items: bookedItems(services, slot) };
      return (await requestAppointment({ body, throwOnError: true })).data;
    },
    onSuccess: ({ id }) => {
      queryClient.invalidateQueries({ queryKey: APPOINTMENTS_KEY });
      router.dismissAll();
      router.push({ pathname: "/horario/[id]", params: { id } });
    },
  });

  return (
    <Screen
      footer={
        <>
          <FormError error={mutation.error} />
          <Button busy={mutation.isPending} onPress={() => mutation.mutate()}>
            Pedir este horário
          </Button>
          {mutation.isError && (
            <Button variant="outline" onPress={() => router.back()}>
              Escolher outro horário
            </Button>
          )}
        </>
      }
    >
      <Card>
        <Text variant="heading">{capitalize(formatMoment(slot.startsAt))}</Text>
        <Text tone="muted">{unit.unit.name}</Text>
        {services.map((service, index) => (
          <Row
            key={service.id}
            label={`${service.name} com ${slot.professionals[index]?.name}`}
            value={formatMoney(service.price)}
          />
        ))}
        <Row strong label="Total" value={formatMoney(services.reduce((sum, { price }) => sum + price, 0))} />
      </Card>
      <Notice>
        O horário fica reservado para você e a recepção confirma em seguida. O pagamento é feito no estabelecimento.
      </Notice>
    </Screen>
  );
}
