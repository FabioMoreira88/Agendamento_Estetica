import { cancelMyAppointment, type OwnAppointment } from "@agendamento-estetica/api-client";
import { maskPhone } from "@agendamento-estetica/masks";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useLocalSearchParams, useRouter } from "expo-router";
import { useState } from "react";
import { Linking } from "react-native";
import { Button } from "@/components/button";
import { Badge, Card, Row } from "@/components/card";
import { Confirm } from "@/components/confirm";
import { Loaded, Notice } from "@/components/feedback";
import { Field } from "@/components/field";
import { Screen } from "@/components/screen";
import { Text } from "@/components/text";
import { describeStatus, unitsQuery } from "@/lib/booking";
import { capitalize, formatAddress, formatMoment, formatMoney } from "@/lib/format";
import { APPOINTMENTS_KEY, appointmentQuery, BALANCE_KEY, balanceQuery } from "@/lib/own-data";

export default function AppointmentScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const appointment = useQuery(appointmentQuery(id));
  return (
    <Screen onRefresh={() => appointment.refetch()} refreshing={appointment.isRefetching}>
      <Loaded query={appointment}>{(data) => <Details appointment={data} />}</Loaded>
    </Screen>
  );
}

function Details({ appointment }: { appointment: OwnAppointment }) {
  const router = useRouter();
  const [asking, setAsking] = useState(false);
  const balance = useQuery(balanceQuery);
  const { id, unit, startsAt, items, totalPrice, changeableUntil, cancellable, reschedulable, cancellation } =
    appointment;
  const status = describeStatus(appointment);
  const deposit = balance.data?.deposits
    .filter(({ appointmentId }) => appointmentId === id)
    .reduce((total, { amount }) => total + amount, 0);
  const waiting = appointment.status === "PENDING" || appointment.status === "CONFIRMED";

  return (
    <>
      <Card>
        <Badge tone={status.tone}>{status.label}</Badge>
        <Text variant="heading">{capitalize(formatMoment(startsAt))}</Text>
        {items.map(({ service, professional, price }) => (
          <Row key={service.id} label={`${service.name} com ${professional.name}`} value={formatMoney(price)} />
        ))}
        <Row strong label="Total" value={formatMoney(totalPrice)} />
        {!!deposit && <Row label="Sinal pago" value={formatMoney(deposit)} />}
      </Card>
      {status.tone === "waiting" && (
        <Notice>A recepção ainda vai confirmar este pedido. Você recebe um aviso com a resposta.</Notice>
      )}
      {cancellation && (
        <Notice>
          {[
            cancellation.cancelledBy === "CLIENT" ? "Cancelado a seu pedido." : "Cancelado pela unidade.",
            cancellation.reason && `Motivo: ${cancellation.reason}`,
          ]
            .filter(Boolean)
            .join(" ")}
        </Notice>
      )}
      <Place unitId={unit.id} name={unit.name} />
      {(cancellable || reschedulable) && changeableUntil && (
        <Text tone="muted">Você pode mudar ou cancelar pelo aplicativo até {formatMoment(changeableUntil)}.</Text>
      )}
      {waiting && !cancellable && !reschedulable && status.tone !== "neutral" && (
        <Text tone="muted">Para mudar ou cancelar este horário, fale com a unidade.</Text>
      )}
      {reschedulable && (
        <Button
          variant="outline"
          onPress={() => router.push({ pathname: "/horario/[id]/remarcar", params: { id } })}
        >
          Remarcar
        </Button>
      )}
      {cancellable && (
        <Button variant="outline" onPress={() => setAsking(true)}>
          Cancelar horário
        </Button>
      )}
      {asking && <CancelDialog appointment={appointment} deposit={deposit} onClose={() => setAsking(false)} />}
    </>
  );
}

function CancelDialog({
  appointment: { id, version },
  deposit,
  onClose,
}: {
  appointment: OwnAppointment;
  deposit?: number;
  onClose: () => void;
}) {
  const queryClient = useQueryClient();
  const [reason, setReason] = useState("");
  const mutation = useMutation({
    mutationFn: () =>
      cancelMyAppointment({ path: { id }, body: { version, reason: reason.trim() || undefined }, throwOnError: true }),
    onSuccess: ({ data }) => {
      queryClient.setQueryData(appointmentQuery(id).queryKey, data);
      onClose();
    },
    onSettled: () => {
      queryClient.invalidateQueries({ queryKey: APPOINTMENTS_KEY });
      queryClient.invalidateQueries({ queryKey: BALANCE_KEY });
    },
  });
  return (
    <Confirm
      open
      title="Cancelar este horário?"
      message={
        deposit
          ? `O horário fica livre para outra pessoa. O sinal de ${formatMoney(deposit)} vira crédito para você usar depois.`
          : "O horário fica livre para outra pessoa."
      }
      action="Cancelar horário"
      busy={mutation.isPending}
      error={mutation.error}
      onConfirm={() => mutation.mutate()}
      onClose={onClose}
    >
      <Field label="Motivo (opcional)" value={reason} onChangeText={setReason} maxLength={200} />
    </Confirm>
  );
}

function Place({ unitId, name }: { unitId: string; name: string }) {
  const units = useQuery(unitsQuery);
  const place = units.data?.find(({ unit }) => unit.id === unitId);
  const address = place?.address && formatAddress(place.address);
  const phone = place?.phone;
  return (
    <Card>
      <Text variant="heading">{name}</Text>
      {address && <Text>{address}</Text>}
      {address && (
        <Button
          variant="link"
          onPress={() =>
            Linking.openURL(`https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(address)}`)
          }
        >
          Ver no mapa
        </Button>
      )}
      {phone && (
        <Button variant="link" onPress={() => Linking.openURL(`tel:${phone.replace(/[^\d+]/g, "")}`)}>
          {`Ligar para ${maskPhone(phone)}`}
        </Button>
      )}
    </Card>
  );
}
