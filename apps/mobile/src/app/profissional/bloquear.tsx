import { createScheduleBlock } from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useRouter } from "expo-router";
import { useState } from "react";
import { StyleSheet, View } from "react-native";
import { Button } from "@/components/button";
import { Choice } from "@/components/choice";
import { DayStrip } from "@/components/day-strip";
import { FormError, Notice } from "@/components/feedback";
import { Field } from "@/components/field";
import { Screen } from "@/components/screen";
import { Text } from "@/components/text";
import { isTime, TimeField } from "@/components/time-field";
import { useProfessional } from "@/components/use-professional";
import { BLOCKS, canInUnit } from "@/lib/access";
import { addDays, todayIn } from "@/lib/booking";
import { capitalize, formatDay } from "@/lib/format";
import { fieldError } from "@/lib/problem";
import { AGENDA_KEY } from "@/lib/work";

const DAYS_AHEAD = 180;

export default function BlockScreen() {
  const router = useRouter();
  const queryClient = useQueryClient();
  const { profile, id: professionalId, units } = useProfessional();
  const allowed = units.filter(({ id }) => canInUnit(profile, BLOCKS, id));
  const today = todayIn(allowed[0]?.timeZone ?? "America/Sao_Paulo");
  const days = Array.from({ length: DAYS_AHEAD }, (_, index) => addDays(today, index));
  const [unitId, setUnitId] = useState(allowed[0]?.id ?? "");
  const [length, setLength] = useState<"hours" | "days">("hours");
  const [first, setFirst] = useState(today);
  const [last, setLast] = useState(today);
  const [from, setFrom] = useState("");
  const [to, setTo] = useState("");
  const [reason, setReason] = useState("");
  const wholeDays = length === "days";
  const mutation = useMutation({
    mutationFn: async () => {
      const body = {
        unitId,
        professionalId,
        startsAt: wholeDays ? `${first}T00:00` : `${first}T${from}`,
        endsAt: wholeDays ? `${addDays(last, 1)}T00:00` : `${first}T${to}`,
        reason: reason.trim() || undefined,
      };
      return (await createScheduleBlock({ body, throwOnError: true })).data;
    },
    onSuccess: () => queryClient.invalidateQueries({ queryKey: AGENDA_KEY }),
  });

  if (mutation.data) {
    const affected = mutation.data.affectedAppointments ?? 0;
    return (
      <Screen>
        <Notice>
          {affected === 0
            ? "Agenda bloqueada."
            : `Agenda bloqueada. ${affected === 1 ? "Um horário já estava marcado" : `${affected} horários já estavam marcados`} neste período e não foram cancelados. Avise a recepção.`}
        </Notice>
        <Button onPress={() => router.back()}>Voltar para a agenda</Button>
      </Screen>
    );
  }
  return (
    <Screen
      footer={
        <>
          <FormError error={mutation.error} />
          <Button
            busy={mutation.isPending}
            disabled={!unitId || (!wholeDays && (!isTime(from) || !isTime(to)))}
            onPress={() => mutation.mutate()}
          >
            Bloquear
          </Button>
        </>
      }
    >
      {allowed.length > 1 && (
        <Choice
          label="Unidade"
          value={unitId}
          onChange={setUnitId}
          options={allowed.map(({ id, name }) => ({ value: id, label: name }))}
        />
      )}
      <Choice
        label="Duração"
        value={length}
        onChange={setLength}
        options={[
          { value: "hours", label: "Algumas horas" },
          { value: "days", label: "Dias inteiros" },
        ]}
      />
      <View style={styles.group}>
        <Text variant="heading">{wholeDays ? "Do dia" : "Dia"}</Text>
        <DayStrip
          key={first}
          days={days}
          value={first}
          onChange={(day) => {
            setFirst(day);
            if (day > last) setLast(day);
          }}
        />
        <Text tone="muted">{capitalize(formatDay(first))}</Text>
      </View>
      {wholeDays ? (
        <View style={styles.group}>
          <Text variant="heading">Até o dia</Text>
          <DayStrip key={`${first} ${last}`} days={days.filter((day) => day >= first)} value={last} onChange={setLast} />
          <Text tone="muted">{capitalize(formatDay(last))}</Text>
        </View>
      ) : (
        <View style={styles.times}>
          <View style={styles.time}>
            <TimeField label="Início" value={from} onChange={setFrom} />
          </View>
          <View style={styles.time}>
            <TimeField label="Fim" value={to} onChange={setTo} />
          </View>
        </View>
      )}
      <Field
        label="Motivo (opcional)"
        hint="A recepção vê o motivo."
        value={reason}
        onChangeText={setReason}
        maxLength={200}
        error={fieldError(mutation.error, "reason")}
      />
    </Screen>
  );
}

const styles = StyleSheet.create({
  group: { gap: 10 },
  times: { flexDirection: "row", gap: 12 },
  time: { flex: 1 },
});
