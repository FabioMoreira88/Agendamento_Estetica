import type { UseQueryResult } from "@tanstack/react-query";
import type { ReactNode } from "react";
import { ActivityIndicator, View } from "react-native";
import { toProblem } from "@/lib/problem";
import { radius } from "@/theme";
import { Button } from "./button";
import { Text } from "./text";
import { themedStyles, useTheme } from "./theme-provider";

export function Loading() {
  const styles = useStyles();
  const { colors } = useTheme();
  return (
    <View style={styles.center}>
      <ActivityIndicator size="large" color={colors.primary} accessibilityLabel="Carregando" />
    </View>
  );
}

export function Notice({ children, tone = "info" }: { children: string; tone?: "info" | "danger" }) {
  const styles = useStyles();
  return (
    <View
      accessibilityRole={tone === "danger" ? "alert" : undefined}
      style={[styles.notice, tone === "danger" && styles.danger]}
    >
      <Text tone={tone === "danger" ? "danger" : "text"}>{children}</Text>
    </View>
  );
}

/** O erro de uma ação. Os erros de campo já aparecem ao lado de cada um. */
export function FormError({ error }: { error: unknown }) {
  if (!error) return null;
  const problem = toProblem(error);
  return <Notice tone="danger">{problem.fields?.length ? "Confira os campos destacados." : problem.detail}</Notice>;
}

/** Espera, erro ou os dados de uma consulta. Um erro ao atualizar não esconde o que já estava na tela. */
export function Loaded<T>({ query, children }: { query: UseQueryResult<T>; children: (data: T) => ReactNode }) {
  const styles = useStyles();
  if (query.data !== undefined) return children(query.data);
  if (!query.isError) return <Loading />;
  return (
    <View style={styles.failure}>
      <Notice tone="danger">{toProblem(query.error).detail}</Notice>
      <Button variant="outline" onPress={() => query.refetch()}>
        Tentar de novo
      </Button>
    </View>
  );
}

const useStyles = themedStyles(({ colors }) => ({
  center: { paddingVertical: 48, alignItems: "center" },
  notice: { backgroundColor: colors.secondary, borderRadius: radius, padding: 14 },
  danger: { backgroundColor: "#fbe7e6" },
  failure: { gap: 12 },
}));
