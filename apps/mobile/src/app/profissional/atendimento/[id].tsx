import { changeAppointmentStatus, type Appointment, type AppointmentDetails } from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useLocalSearchParams, useRouter } from "expo-router";
import { useState } from "react";
import { Button } from "@/components/button";
import { Badge, Card, Row } from "@/components/card";
import { Confirm } from "@/components/confirm";
import { FormError, Loaded } from "@/components/feedback";
import { Screen } from "@/components/screen";
import { Text } from "@/components/text";
import { useProfessional } from "@/components/use-professional";
import { canInUnit, HEALTH_RECORD } from "@/lib/access";
import { capitalize, formatDay, formatTime } from "@/lib/format";
import { AGENDA_KEY, appointmentDetailsQuery, COMMISSIONS_KEY, STATUS } from "@/lib/work";

type Status = Appointment["status"];

/** As mudanças que se fazem durante o atendimento. Cancelar pede mais informações e fica com a recepção. */
const ACTIONS: { status: Status; label: string; question?: string }[] = [
  { status: "IN_PROGRESS", label: "Iniciar atendimento" },
  { status: "COMPLETED", label: "Concluir atendimento", question: "O atendimento inteiro terminou?" },
  { status: "CONFIRMED", label: "Confirmar horário" },
  { status: "NO_SHOW", label: "Marcar falta", question: "O cliente não veio?" },
];

export default function AttendanceScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const details = useQuery(appointmentDetailsQuery(id));
  return (
    <Screen onRefresh={() => details.refetch()} refreshing={details.isRefetching}>
      <Loaded query={details}>{(data) => <Details details={data} />}</Loaded>
    </Screen>
  );
}

function Details({ details: { appointment, clientPreferences, clientNotes } }: { details: AppointmentDetails }) {
  const router = useRouter();
  const queryClient = useQueryClient();
  const { profile, id: professionalId } = useProfessional();
  const [asking, setAsking] = useState<(typeof ACTIONS)[number]>();
  const { id, client, unit, status, startsAt, items, notes, nextStatuses, version } = appointment;
  const mutation = useMutation({
    mutationFn: (next: Status) =>
      changeAppointmentStatus({ path: { id }, body: { version, status: next }, throwOnError: true }),
    onSuccess: () => setAsking(undefined),
    onSettled: () => {
      queryClient.invalidateQueries({ queryKey: AGENDA_KEY });
      queryClient.invalidateQueries({ queryKey: COMMISSIONS_KEY });
    },
  });
  const actions = ACTIONS.filter((action) => nextStatuses.includes(action.status));

  return (
    <>
      <Card>
        <Badge tone={STATUS[status].tone}>{STATUS[status].label}</Badge>
        <Text variant="title">{client.name}</Text>
        <Text>{`${capitalize(formatDay(startsAt))}, ${unit.name}`}</Text>
        {items.map(({ service, professional, resources, startsAt: from, endsAt }) => (
          <Row
            key={service.id}
            label={[
              service.name,
              professional.id !== professionalId && `com ${professional.name}`,
              resources.length > 0 && resources.join(", "),
            ]
              .filter(Boolean)
              .join(", ")}
            value={`${formatTime(from)} às ${formatTime(endsAt)}`}
          />
        ))}
      </Card>
      {!asking && <FormError error={mutation.error} />}
      {actions.map((action, index) => (
        <Button
          key={action.status}
          variant={index === 0 ? "primary" : "outline"}
          busy={mutation.isPending && mutation.variables === action.status}
          onPress={() => {
            mutation.reset();
            if (action.question) setAsking(action);
            else mutation.mutate(action.status);
          }}
        >
          {action.label}
        </Button>
      ))}
      {[
        { title: "Observações do agendamento", text: notes },
        { title: "Preferências do cliente", text: clientPreferences },
        { title: "Observações do cadastro", text: clientNotes },
      ].map(
        ({ title, text }) =>
          text && (
            <Card key={title}>
              <Text variant="strong">{title}</Text>
              <Text>{text}</Text>
            </Card>
          ),
      )}
      {canInUnit(profile, HEALTH_RECORD, unit.id) && (
        <Button
          variant="outline"
          onPress={() => router.push({ pathname: "/profissional/ficha/[id]", params: { id: client.id } })}
        >
          Ficha de saúde
        </Button>
      )}
      <Button
        variant="outline"
        onPress={() =>
          router.push({ pathname: "/profissional/cliente/[id]", params: { id: client.id, nome: client.name } })
        }
      >
        Histórico com você
      </Button>
      {asking && (
        <Confirm
          open
          title={asking.label}
          message={asking.question!}
          action={asking.label}
          variant="primary"
          busy={mutation.isPending}
          error={mutation.error}
          onConfirm={() => mutation.mutate(asking.status)}
          onClose={() => setAsking(undefined)}
        />
      )}
    </>
  );
}
