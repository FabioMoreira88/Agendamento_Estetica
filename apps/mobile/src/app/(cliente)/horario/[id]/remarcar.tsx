import {
  rescheduleMyAppointment,
  type AvailableSlot,
  type OnlineService,
  type OnlineUnit,
  type OwnAppointment,
} from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useLocalSearchParams, useRouter } from "expo-router";
import { useState } from "react";
import { Button } from "@/components/button";
import { Card, Row } from "@/components/card";
import { FormError, Loaded, Notice } from "@/components/feedback";
import { Screen } from "@/components/screen";
import { Text } from "@/components/text";
import { TimePicker } from "@/components/time-picker";
import { bookedItems, servicesQuery, unitsQuery } from "@/lib/booking";
import { capitalize, formatMoment } from "@/lib/format";
import { APPOINTMENTS_KEY, appointmentQuery, BALANCE_KEY } from "@/lib/own-data";

export default function RescheduleScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const appointment = useQuery(appointmentQuery(id));
  const units = useQuery(unitsQuery);
  const services = useQuery(servicesQuery(appointment.data?.unit.id ?? ""));
  if (!appointment.data || !units.data || !services.data) {
    const pending = [appointment, units, services].find(({ isError }) => isError) ?? appointment;
    return (
      <Screen>
        <Loaded query={{ ...pending, data: undefined } as typeof appointment}>{() => null}</Loaded>
      </Screen>
    );
  }
  const unit = units.data.find((option) => option.unit.id === appointment.data.unit.id);
  if (!unit || !appointment.data.reschedulable) {
    return (
      <Screen>
        <Text>Este horário não pode mais ser remarcado pelo aplicativo. Fale com a unidade.</Text>
      </Screen>
    );
  }
  return <Reschedule appointment={appointment.data} unit={unit} services={services.data} />;
}

function Reschedule({
  appointment: { id, version, startsAt, items, awaitingReply },
  unit,
  services,
}: {
  appointment: OwnAppointment;
  unit: OnlineUnit;
  services: OnlineService[];
}) {
  const router = useRouter();
  const queryClient = useQueryClient();
  const [slot, setSlot] = useState<AvailableSlot>();
  const chosen = items.map(({ service, professional }) => ({
    ...service,
    professionals: services.find((option) => option.id === service.id)?.professionals ?? [professional],
  }));
  const mutation = useMutation({
    mutationFn: async (to: AvailableSlot) => {
      const body = { version, startsAt: to.startsAt, items: bookedItems(chosen, to) };
      return (await rescheduleMyAppointment({ path: { id }, body, throwOnError: true })).data;
    },
    onSuccess: (updated) => {
      queryClient.setQueryData(appointmentQuery(id).queryKey, updated);
      router.back();
    },
    onSettled: () => {
      queryClient.invalidateQueries({ queryKey: APPOINTMENTS_KEY });
      queryClient.invalidateQueries({ queryKey: BALANCE_KEY });
    },
  });

  if (slot) {
    return (
      <Screen
        footer={
          <>
            <FormError error={mutation.error} />
            <Button busy={mutation.isPending} onPress={() => mutation.mutate(slot)}>
              Remarcar para este horário
            </Button>
            <Button
              variant="outline"
              disabled={mutation.isPending}
              onPress={() => {
                mutation.reset();
                setSlot(undefined);
              }}
            >
              Escolher outro horário
            </Button>
          </>
        }
      >
        <Card>
          <Row label="Antes" value={capitalize(formatMoment(startsAt))} />
          <Row strong label="Agora" value={capitalize(formatMoment(slot.startsAt))} />
          {chosen.map((service, index) => (
            <Row key={service.id} label={service.name} value={slot.professionals[index]?.name ?? ""} />
          ))}
        </Card>
        {!awaitingReply && <Notice>A recepção confirma de novo depois da mudança.</Notice>}
      </Screen>
    );
  }
  return (
    <Screen>
      <Text tone="muted">Hoje está marcado para {formatMoment(startsAt)}.</Text>
      <TimePicker
        unit={unit}
        services={chosen}
        preferred={Object.fromEntries(items.map(({ service, professional }) => [service.id, professional.id]))}
        appointmentId={id}
        onPick={setSlot}
      />
    </Screen>
  );
}
