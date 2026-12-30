import { findImage, imageUrl, listUnitImages, type UnitSummary } from "@agendamento-estetica/api-client";
import { useQuery } from "@tanstack/react-query";
import { Image, StyleSheet, View } from "react-native";
import { unitsQuery } from "@/lib/booking";
import { upcomingQuery } from "@/lib/own-data";
import { SERVER } from "@/lib/server";
import { useBookingDraft } from "./booking-draft";
import { useSession } from "./session-provider";
import { Text } from "./text";

/** A mesma imagem que o sistema web mostra para a equipe. Sem imagem cadastrada, o aplicativo fica como está. */
function useCurrentImage(): { uri: string; unit?: UnitSummary } | undefined {
  const { status, isClient, professional } = useSession();
  const [draft] = useBookingDraft();
  const signedIn = status === "in";
  const images = useQuery({
    queryKey: ["unit-images"],
    queryFn: async () => (await listUnitImages({ throwOnError: true })).data,
    enabled: signedIn,
  });
  const hasImages = !!images.data?.length;
  const online = useQuery({ ...unitsQuery, enabled: signedIn && isClient && hasImages });
  const upcoming = useQuery({ ...upcomingQuery, enabled: signedIn && isClient && hasImages });
  if (!signedIn || !images.data) return undefined;

  const units = isClient ? (online.data ?? []).map(({ unit }) => unit) : (professional?.units ?? []);
  // Com várias unidades, vale para o cliente a que ele está marcando ou a do próximo horário dele.
  const chosen = isClient ? (draft.unit?.unit ?? upcoming.data?.[0]?.unit) : undefined;
  const image = findImage(images.data, chosen, units);
  return (
    image && {
      uri: SERVER + imageUrl(image),
      unit: chosen ?? (units.length === 1 ? units[0] : undefined),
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
