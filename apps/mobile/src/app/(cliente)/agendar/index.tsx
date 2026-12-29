import type { OnlineService, OnlineUnit } from "@agendamento-estetica/api-client";
import { maskPhone } from "@agendamento-estetica/masks";
import Ionicons from "@expo/vector-icons/Ionicons";
import { useQuery } from "@tanstack/react-query";
import { useRouter } from "expo-router";
import { useState } from "react";
import { Pressable, StyleSheet, View } from "react-native";
import { useBookingDraft } from "@/components/booking-draft";
import { Button } from "@/components/button";
import { Choice } from "@/components/choice";
import { Loaded } from "@/components/feedback";
import { Screen } from "@/components/screen";
import { Text } from "@/components/text";
import { servicesQuery, unitsQuery } from "@/lib/booking";
import { formatAddress, formatDuration, formatMoney } from "@/lib/format";
import { colors, radius } from "@/theme";

export default function ServicesScreen() {
  const units = useQuery(unitsQuery);
  if (!units.data) {
    return (
      <Screen>
        <Loaded query={units}>{() => null}</Loaded>
      </Screen>
    );
  }
  const open = units.data.filter(({ onlineBooking }) => onlineBooking);
  if (open.length === 0) {
    return (
      <Screen>
        <Text>O agendamento pelo aplicativo não está disponível agora. Fale com a recepção.</Text>
        {units.data.map(({ unit, phone }) => (
          <Text key={unit.id} tone="muted">
            {[unit.name, phone && maskPhone(phone)].filter(Boolean).join(", ")}
          </Text>
        ))}
      </Screen>
    );
  }
  return <ServicePicker units={open} />;
}

function ServicePicker({ units }: { units: OnlineUnit[] }) {
  const router = useRouter();
  const [draft, setDraft] = useBookingDraft();
  const [unitId, setUnitId] = useState(draft.unit?.unit.id ?? units[0]!.unit.id);
  const [selected, setSelected] = useState<OnlineService[]>([]);
  const unit = units.find((candidate) => candidate.unit.id === unitId) ?? units[0]!;
  const services = useQuery(servicesQuery(unit.unit.id));
  const total = selected.reduce((sum, { price }) => sum + price, 0);
  const minutes = selected.reduce((sum, { durationMinutes }) => sum + durationMinutes, 0);

  const toggle = (service: OnlineService) =>
    setSelected((previous) =>
      previous.some(({ id }) => id === service.id)
        ? previous.filter(({ id }) => id !== service.id)
        : [...previous, service],
    );

  return (
    <Screen
      footer={
        <>
          {selected.length > 0 && (
            <Text variant="strong">
              {formatMoney(total)}, {formatDuration(minutes)}
            </Text>
          )}
          <Button
            disabled={selected.length === 0}
            onPress={() => {
              setDraft({ unit, services: selected });
              router.push("/agendar/horario");
            }}
          >
            Escolher horário
          </Button>
        </>
      }
    >
      {units.length > 1 && (
        <View style={styles.group}>
          <Text variant="heading">Unidade</Text>
          <Choice
            label="Unidade"
            value={unit.unit.id}
            onChange={(id) => {
              setUnitId(id);
              setSelected([]);
            }}
            options={units.map((option) => ({ value: option.unit.id, label: option.unit.name }))}
          />
          {unit.address && <Text tone="muted">{formatAddress(unit.address)}</Text>}
        </View>
      )}
      <Loaded query={services}>
        {(list) =>
          list.length === 0 ? (
            <Text tone="muted">Esta unidade ainda não tem serviços para agendar pelo aplicativo.</Text>
          ) : (
            [...new Set(list.map(({ category }) => category))].map((category) => (
              <View key={category} style={styles.group}>
                <Text variant="heading">{category}</Text>
                {list
                  .filter((service) => service.category === category)
                  .map((service) => (
                    <ServiceOption
                      key={service.id}
                      service={service}
                      selected={selected.some(({ id }) => id === service.id)}
                      onToggle={() => toggle(service)}
                    />
                  ))}
              </View>
            ))
          )
        }
      </Loaded>
    </Screen>
  );
}

function ServiceOption({
  service: { name, description, price, durationMinutes },
  selected,
  onToggle,
}: {
  service: OnlineService;
  selected: boolean;
  onToggle: () => void;
}) {
  return (
    <Pressable
      accessibilityRole="checkbox"
      accessibilityLabel={`${name}, ${formatMoney(price)}, ${formatDuration(durationMinutes)}`}
      accessibilityState={{ checked: selected }}
      aria-checked={selected}
      onPress={onToggle}
      style={[styles.option, selected && styles.selected]}
    >
      <View style={styles.text}>
        <Text variant="strong">{name}</Text>
        {description && (
          <Text variant="small" tone="muted">
            {description}
          </Text>
        )}
        <Text variant="small">
          {formatMoney(price)}, {formatDuration(durationMinutes)}
        </Text>
      </View>
      <Ionicons
        name={selected ? "checkmark-circle" : "ellipse-outline"}
        size={26}
        color={selected ? colors.primary : colors.muted}
      />
    </Pressable>
  );
}

const styles = StyleSheet.create({
  group: { gap: 10 },
  option: {
    flexDirection: "row",
    alignItems: "center",
    gap: 12,
    padding: 14,
    borderRadius: radius,
    borderWidth: 1.5,
    borderColor: colors.border,
    backgroundColor: colors.card,
  },
  selected: { borderColor: colors.primary },
  text: { flex: 1, gap: 2 },
});
