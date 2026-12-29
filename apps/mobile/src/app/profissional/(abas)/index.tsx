import { deleteScheduleBlock, type ScheduleBlock } from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useRouter } from "expo-router";
import { useState } from "react";
import { StyleSheet, View } from "react-native";
import { Button } from "@/components/button";
import { Badge, Card } from "@/components/card";
import { Confirm } from "@/components/confirm";
import { DayStrip } from "@/components/day-strip";
import { Loaded } from "@/components/feedback";
import { Hero } from "@/components/hero";
import { Screen } from "@/components/screen";
import { Text } from "@/components/text";
import { useProfessional } from "@/components/use-professional";
import { BLOCKS, canInUnit } from "@/lib/access";
import { addDays, todayIn } from "@/lib/booking";
import { capitalize, formatDay, formatMoment, formatTime } from "@/lib/format";
import { AGENDA_KEY, agendaQuery, STATUS, type AgendaEntry } from "@/lib/work";

const DAYS_BEFORE = 30;
const DAYS_AFTER = 120;

export default function AgendaScreen() {
  const router = useRouter();
  const { profile, id, units } = useProfessional();
  const today = todayIn(units[0]?.timeZone ?? "America/Sao_Paulo");
  const [date, setDate] = useState(today);
  const [opened, setOpened] = useState<ScheduleBlock>();
  const agenda = useQuery(agendaQuery(id, date));
  const days = Array.from({ length: DAYS_BEFORE + DAYS_AFTER + 1 }, (_, index) =>
    addDays(today, index - DAYS_BEFORE),
  );
  const mayBlock = units.some((unit) => canInUnit(profile, BLOCKS, unit.id));

  return (
    <Screen
      top
      onRefresh={() => agenda.refetch()}
      refreshing={agenda.isRefetching}
      footer={
        mayBlock && (
          <Button variant="outline" onPress={() => router.push("/profissional/bloquear")}>
            Bloquear horário
          </Button>
        )
      }
    >
      <Hero art="care" title="Sua agenda" subtitle="Escolha o dia para ver os atendimentos" />
      <DayStrip key={date} days={days} value={date} onChange={setDate} />
      <View style={styles.title}>
        <Text variant="heading">{date === today ? `Hoje, ${formatDay(date)}` : capitalize(formatDay(date))}</Text>
        {date !== today && (
          <Button variant="link" onPress={() => setDate(today)}>
            Ir para hoje
          </Button>
        )}
      </View>
      <Loaded query={agenda}>
        {(entries) =>
          entries.length === 0 ? (
            <Text tone="muted">Nenhum atendimento neste dia.</Text>
          ) : (
            entries.map((entry) =>
              entry.kind === "block" ? (
                <BlockCard
                  key={entry.id}
                  block={entry.block}
                  onPress={
                    entry.block.professional && canInUnit(profile, BLOCKS, entry.block.unit.id)
                      ? () => setOpened(entry.block)
                      : undefined
                  }
                />
              ) : (
                <VisitCard key={entry.id} entry={entry} showUnit={units.length > 1} />
              ),
            )
          )
        }
      </Loaded>
      {opened && <ReleaseDialog block={opened} onClose={() => setOpened(undefined)} />}
    </Screen>
  );
}

function VisitCard({
  entry: { appointment, services, startsAt, endsAt },
  showUnit,
}: {
  entry: Extract<AgendaEntry, { kind: "appointment" }>;
  showUnit: boolean;
}) {
  const router = useRouter();
  const { label, tone } = STATUS[appointment.status];
  const time = `${formatTime(startsAt)} às ${formatTime(endsAt)}`;
  return (
    <Card
      label={`${time}, ${appointment.client.name}, ${services}, ${label}`}
      onPress={() => router.push({ pathname: "/profissional/atendimento/[id]", params: { id: appointment.id } })}
    >
      <View style={styles.title}>
        <Text variant="strong">{time}</Text>
        <Badge tone={tone}>{label}</Badge>
      </View>
      <Text variant="heading" accessibilityRole="none">
        {appointment.client.name}
      </Text>
      <Text tone="muted">{showUnit ? `${services}, ${appointment.unit.name}` : services}</Text>
    </Card>
  );
}

function describeBlock({ startsAt, endsAt }: ScheduleBlock): string {
  return startsAt.slice(0, 10) === endsAt.slice(0, 10)
    ? `${formatTime(startsAt)} às ${formatTime(endsAt)}`
    : `De ${formatMoment(startsAt)}, até ${formatMoment(endsAt)}`;
}

function BlockCard({ block, onPress }: { block: ScheduleBlock; onPress?: () => void }) {
  const title = block.professional ? "Agenda bloqueada" : "Unidade fechada";
  return (
    <Card label={`${title}, ${describeBlock(block)}`} onPress={onPress}>
      <Text variant="strong">{title}</Text>
      <Text tone="muted">{describeBlock(block)}</Text>
      {block.reason && <Text tone="muted">{block.reason}</Text>}
    </Card>
  );
}

function ReleaseDialog({ block, onClose }: { block: ScheduleBlock; onClose: () => void }) {
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: () => deleteScheduleBlock({ path: { id: block.id }, throwOnError: true }),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: AGENDA_KEY });
      onClose();
    },
  });
  return (
    <Confirm
      open
      title="Liberar a agenda?"
      message={`${describeBlock(block)}. A recepção e os clientes voltam a marcar neste período.`}
      action="Liberar agenda"
      variant="primary"
      busy={mutation.isPending}
      error={mutation.error}
      onConfirm={() => mutation.mutate()}
      onClose={onClose}
    />
  );
}

const styles = StyleSheet.create({
  title: { flexDirection: "row", justifyContent: "space-between", alignItems: "center", gap: 12 },
});
