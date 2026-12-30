import { illustration, type Illustration } from "@agendamento-estetica/illustrations";
import { StyleSheet, View } from "react-native";
import { SvgXml } from "react-native-svg";
import { radius } from "@/theme";
import { Text } from "./text";
import { useTheme } from "./theme-provider";

/** Abre as telas principais com o título e a ilustração do assunto. */
export function Hero({ art, title, subtitle }: { art: Illustration; title: string; subtitle?: string }) {
  const { colors, tones } = useTheme();
  const { color, background } = tones[art];
  return (
    <View style={[styles.hero, { backgroundColor: background }]}>
      <View style={styles.words}>
        <Text variant="title" style={{ color }}>
          {title}
        </Text>
        {subtitle && <Text variant="small">{subtitle}</Text>}
      </View>
      <View aria-hidden importantForAccessibility="no-hide-descendants" accessibilityElementsHidden>
        <SvgXml xml={illustration(art, color, colors.card)} width={150} height={90} />
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  hero: {
    flexDirection: "row",
    alignItems: "center",
    borderRadius: radius,
    paddingLeft: 16,
    paddingVertical: 10,
    overflow: "hidden",
  },
  words: { flex: 1, gap: 4 },
});
