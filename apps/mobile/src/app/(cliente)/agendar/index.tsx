import type { OnlineService, OnlineUnit } from "@agendamento-estetica/api-client";
import { maskPhone } from "@agendamento-estetica/masks";
import Ionicons from "@expo/vector-icons/Ionicons";
import { useQuery } from "@tanstack/react-query";
import { useRouter } from "expo-router";
import { useEffect, useState } from "react";
import { Pressable, View } from "react-native";
import { useBookingDraft } from "@/components/booking-draft";
import { Button } from "@/components/button";
import { Loaded } from "@/components/feedback";
import { Screen } from "@/components/screen";
import { Text } from "@/components/text";
import { themedStyles, useTheme } from "@/components/theme-provider";
import { servicesQuery, unitsQuery } from "@/lib/booking";
import { formatAddress, formatDuration, formatMoney } from "@/lib/format";
import { radius } from "@/theme";

export default function ServicesScreen() {
  const units = useQuery(unitsQuery);
  if (!units.data) {
    return (
      <Screen>
        <Loaded query={units}>{() => null}</Loaded>
      </Screen>
    );
  }
  return <ServicePicker units={units.data} />;
}

const canBook = ({ onlineBooking, hasServices }: OnlineUnit) => onlineBooking && hasServices;

function ServicePicker({ units }: { units: OnlineUnit[] }) {
  const styles = useStyles();
  const router = useRouter();
  const [draft, setDraft] = useBookingDraft();
  const [selected, setSelected] = useState<OnlineService[]>([]);
  const open = units.filter(canBook);
  const unit = open.find((candidate) => candidate.unit.id === draft.unit?.unit.id) ?? open[0];

  // A imagem e a cor das telas acompanham a unidade marcada, inclusive a que já vem marcada.
  useEffect(() => {
    if (unit && !draft.unit) setDraft({ unit, services: [] });
  }, [unit, draft.unit, setDraft]);

  const services = useQuery({ ...servicesQuery(unit?.unit.id ?? ""), enabled: !!unit });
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
        unit && (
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
        )
      }
    >
      <View style={styles.group}>
        <Text variant="heading">{open.length > 1 ? "Escolha a unidade" : "Unidade"}</Text>
        {open.length === 0 && (
          <Text>O agendamento pelo aplicativo não está disponível agora. Fale com a recepção.</Text>
        )}
        <View accessibilityRole="radiogroup" accessibilityLabel="Unidade" style={styles.group}>
          {[...open, ...units.filter((candidate) => !canBook(candidate))].map((option) => (
            <UnitOption
              key={option.unit.id}
              option={option}
              selected={option === unit}
              onSelect={() => {
                if (option === unit) return;
                setDraft({ unit: option, services: [] });
                setSelected([]);
              }}
            />
          ))}
        </View>
      </View>
      {unit && (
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
      )}
    </Screen>
  );
}

/** Uma unidade que não aceita pedidos continua na lista, com o telefone, para a pessoa saber que ela existe. */
function UnitOption({ option, selected, onSelect }: { option: OnlineUnit; selected: boolean; onSelect: () => void }) {
  const styles = useStyles();
  const { colors } = useTheme();
  const { unit, address, phone } = option;
  const available = canBook(option);
  return (
    <Pressable
      accessibilityRole="radio"
      accessibilityLabel={unit.name}
      accessibilityState={{ checked: selected, disabled: !available }}
      aria-checked={selected}
      disabled={!available}
      onPress={onSelect}
      style={[styles.option, selected && styles.selected]}
    >
      <View style={styles.text}>
        <Text variant="strong" tone={available ? undefined : "muted"}>
          {unit.name}
        </Text>
        {address && (
          <Text variant="small" tone="muted">
            {formatAddress(address)}
          </Text>
        )}
        {!available && (
          <Text variant="small" tone="muted">
            {phone ? `Marque com a recepção: ${maskPhone(phone)}` : "Marque com a recepção"}
          </Text>
        )}
      </View>
      {available && (
        <Ionicons
          name={selected ? "radio-button-on" : "radio-button-off"}
          size={26}
          color={selected ? colors.primary : colors.muted}
        />
      )}
    </Pressable>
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
  const styles = useStyles();
  const { colors } = useTheme();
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

const useStyles = themedStyles(({ colors }) => ({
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
}));
