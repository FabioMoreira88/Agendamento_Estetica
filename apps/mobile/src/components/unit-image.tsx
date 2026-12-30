import { findImage, imageUrl, listUnitImages, type UnitSummary } from "@agendamento-estetica/api-client";
import { useQuery } from "@tanstack/react-query";
import { Image, StyleSheet, View } from "react-native";
import { SERVER } from "@/lib/server";
import { useCurrentUnit } from "./current-unit";
import { useSession } from "./session-provider";
import { Text } from "./text";

/** A mesma imagem que o sistema web mostra para a equipe. Sem imagem cadastrada, o aplicativo fica como está. */
function useCurrentImage(): { uri: string; unit?: UnitSummary } | undefined {
  const signedIn = useSession().status === "in";
  const { unit, units } = useCurrentUnit();
  const images = useQuery({
    queryKey: ["unit-images"],
    queryFn: async () => (await listUnitImages({ throwOnError: true })).data,
    enabled: signedIn,
  });
  if (!signedIn || !images.data) return undefined;
  const image = findImage(images.data, unit, units);
  return (
    image && {
      uri: SERVER + imageUrl(image),
      unit: unit ?? (units.length === 1 ? units[0] : undefined),
    }
  );
}

export function TopImage() {
  const current = useCurrentImage();
  if (!current) return null;
  return (
    <View style={styles.top}>
      <Image source={{ uri: current.uri }} style={styles.logo} resizeMode="contain" alt="" />
      {current.unit && (
        <Text variant="small" tone="muted">
          {current.unit.name}
        </Text>
      )}
    </View>
  );
}

/** Só decoração: fica atrás do conteúdo, clara o bastante para não atrapalhar a leitura. */
export function BackgroundImage() {
  const current = useCurrentImage();
  if (!current) return null;
  return (
    <View
      style={styles.background}
      aria-hidden
      importantForAccessibility="no-hide-descendants"
      accessibilityElementsHidden
    >
      <Image source={{ uri: current.uri }} style={styles.faded} resizeMode="contain" alt="" />
    </View>
  );
}

const styles = StyleSheet.create({
  top: { alignItems: "center", gap: 6 },
  logo: { width: "100%", height: 56 },
  background: {
    ...StyleSheet.absoluteFill,
    alignItems: "center",
    justifyContent: "center",
    pointerEvents: "none",
  },
  faded: { width: "80%", height: "60%", opacity: 0.1 },
});
