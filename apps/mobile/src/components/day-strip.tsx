import { FlatList, Pressable } from "react-native";
import { dayParts, formatDay } from "@/lib/format";
import { radius } from "@/theme";
import { Text } from "./text";
import { themedStyles } from "./theme-provider";

const DAY_WIDTH = 62;
const DAY_GAP = 8;

/** Dias em uma linha que rola para o lado. Com `key` igual ao dia, a linha volta até ele quando muda. */
export function DayStrip({ days, value, onChange }: { days: string[]; value: string; onChange: (day: string) => void }) {
  const styles = useStyles();
  return (
    <FlatList
      horizontal
      showsHorizontalScrollIndicator={false}
      data={days}
      keyExtractor={(day) => day}
      initialScrollIndex={Math.max(0, days.indexOf(value) - 2)}
      getItemLayout={(_, index) => ({ length: DAY_WIDTH + DAY_GAP, offset: (DAY_WIDTH + DAY_GAP) * index, index })}
      renderItem={({ item }) => {
        const { weekday, day, month } = dayParts(item);
        const selected = item === value;
        const ink = selected ? styles.selectedText : undefined;
        return (
          <Pressable
            accessibilityRole="radio"
            accessibilityLabel={formatDay(item)}
            accessibilityState={{ checked: selected }}
            aria-checked={selected}
            onPress={() => onChange(item)}
            style={[styles.day, selected && styles.selected]}
          >
            <Text variant="small" style={ink}>
              {weekday}
            </Text>
            <Text variant="heading" accessibilityRole="none" style={ink}>
              {day}
            </Text>
            <Text variant="small" style={ink}>
              {month}
            </Text>
          </Pressable>
        );
      }}
    />
  );
}

const useStyles = themedStyles(({ colors }) => ({
  day: {
    width: DAY_WIDTH,
    marginRight: DAY_GAP,
    paddingVertical: 8,
    alignItems: "center",
    borderRadius: radius,
    borderWidth: 1,
    borderColor: colors.input,
    backgroundColor: colors.card,
  },
  selected: { backgroundColor: colors.primary, borderColor: colors.primary },
  selectedText: { color: colors.onPrimary },
}));
