import type { AvailableSlot, OnlineService, OnlineUnit } from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { Pressable, View } from "react-native";
import { addDays, byPeriod, slotsQuery, todayIn, type Wish } from "@/lib/booking";
import { capitalize, formatDay, formatTime } from "@/lib/format";
import { radius, TOUCH } from "@/theme";
import { Button } from "./button";
import { Choice } from "./choice";
import { DayStrip } from "./day-strip";
import { FormError, Loaded, Notice } from "./feedback";
import { Text } from "./text";
import { themedStyles } from "./theme-provider";

const ANYONE = "qualquer";
/** Quantos dias procurar de uma vez pelo próximo horário livre. */
const SEARCH_DAYS = 14;

/** Escolha de quem atende, do dia e do horário. */
export function TimePicker({
  unit,
  services,
  preferred = {},
  appointmentId,
  onPick,
}: {
  unit: OnlineUnit;
  services: Pick<OnlineService, "id" | "name" | "professionals">[];
  /** Quem já atende cada serviço, ao remarcar. */
  preferred?: Record<string, string>;
  appointmentId?: string;
  onPick: (slot: AvailableSlot) => void;
}) {
  const styles = useStyles();
  const queryClient = useQueryClient();
  const today = todayIn(unit.unit.timeZone);
  const [date, setDate] = useState(today);
  const [chosen, setChosen] = useState<Record<string, string>>(preferred);
  const wish: Wish = {
    unitId: unit.unit.id,
    items: services.map(({ id }) => ({ serviceId: id, professionalId: chosen[id] || undefined })),
    appointmentId,
  };
  const slots = useQuery(slotsQuery(wish, date));
  const days = Array.from({ length: unit.daysAhead + 1 }, (_, index) => addDays(today, index));

  const findNext = useMutation({
    mutationFn: async () => {
      const upcoming = days.filter((day) => day > date).slice(0, SEARCH_DAYS);
      for (const day of upcoming) {
        if ((await queryClient.fetchQuery(slotsQuery(wish, day))).length > 0) return day;
      }
      return undefined;
    },
    onSuccess: (day) => day && setDate(day),
  });
  const pickDay = (day: string) => {
    findNext.reset();
    setDate(day);
  };

  return (
    <View style={styles.box}>
      {services.map((service) => {
        const professionals = service.professionals;
        if (professionals.length < 2) return null;
        return (
          <View key={service.id} style={styles.group}>
            <Text variant="heading">{services.length > 1 ? `Quem faz ${service.name}` : "Quem atende"}</Text>
            <Choice
              label={`Quem faz ${service.name}`}
              value={chosen[service.id] || ANYONE}
              onChange={(id) => {
                findNext.reset();
                setChosen({ ...chosen, [service.id]: id === ANYONE ? "" : id });
              }}
              options={[{ value: ANYONE, label: "Qualquer pessoa" }, ...professionals.map(({ id, name }) => ({ value: id, label: name }))]}
            />
          </View>
        );
      })}
      <View style={styles.group}>
        <Text variant="heading">Dia</Text>
        <DayStrip key={date} days={days} value={date} onChange={pickDay} />
        <Text tone="muted">{capitalize(formatDay(date))}</Text>
      </View>
      <Loaded query={slots}>
        {(found) =>
          found.length === 0 ? (
            <View style={styles.group}>
              <Notice>
                {findNext.isSuccess && !findNext.data
                  ? "Também não há horários nas duas semanas seguintes. Fale com a unidade ou escolha outro dia."
                  : "Não há horários livres neste dia."}
              </Notice>
              <FormError error={findNext.error} />
              <Button variant="outline" busy={findNext.isPending} onPress={() => findNext.mutate()}>
                Procurar o próximo dia livre
              </Button>
            </View>
          ) : (
            byPeriod(found).map(({ label, slots: inPeriod }) => (
              <View key={label} style={styles.group}>
                <Text variant="heading">{label}</Text>
                <View style={styles.slots}>
                  {inPeriod.map((slot) => (
                    <Pressable
                      key={slot.startsAt}
                      accessibilityRole="button"
                      onPress={() => onPick(slot)}
                      style={({ pressed }) => [styles.slot, pressed && styles.pressed]}
                    >
                      <Text variant="strong">{formatTime(slot.startsAt)}</Text>
                    </Pressable>
                  ))}
                </View>
              </View>
            ))
          )
        }
      </Loaded>
    </View>
  );
}

const useStyles = themedStyles(({ colors }) => ({
  box: { gap: 24 },
  group: { gap: 10 },
  slots: { flexDirection: "row", flexWrap: "wrap", gap: 8 },
  slot: {
    minHeight: TOUCH,
    minWidth: 84,
    alignItems: "center",
    justifyContent: "center",
    borderRadius: radius,
    borderWidth: 1,
    borderColor: colors.input,
    backgroundColor: colors.card,
  },
  pressed: { backgroundColor: colors.secondary },
}));
