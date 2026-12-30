import type { ReactNode } from "react";
import { KeyboardAvoidingView, Platform, RefreshControl, ScrollView, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { BackgroundImage, TopImage } from "./unit-image";
import { themedStyles, useTheme } from "./theme-provider";

/**
 * Corpo rolável de uma tela.
 *
 * @param top a tela não tem cabeçalho: deixa espaço para a barra do aparelho e mostra a marca da unidade
 * @param footer fica preso embaixo, para a ação principal estar sempre à mão
 */
export function Screen({
  children,
  top,
  footer,
  onRefresh,
  refreshing = false,
}: {
  children: ReactNode;
  top?: boolean;
  footer?: ReactNode;
  onRefresh?: () => void;
  refreshing?: boolean;
}) {
  const styles = useStyles();
  const { colors } = useTheme();
  const insets = useSafeAreaInsets();
  return (
    <KeyboardAvoidingView style={styles.screen} behavior={Platform.OS === "ios" ? "padding" : undefined}>
      <BackgroundImage />
      <ScrollView
        style={styles.fill}
        contentContainerStyle={[
          styles.content,
          { paddingTop: top ? insets.top + 20 : 20, paddingBottom: footer ? 20 : insets.bottom + 28 },
        ]}
        keyboardShouldPersistTaps="handled"
        refreshControl={
          onRefresh && <RefreshControl refreshing={refreshing} onRefresh={onRefresh} tintColor={colors.primary} />
        }
      >
        {top && <TopImage />}
        {children}
      </ScrollView>
      {footer && <View style={[styles.footer, { paddingBottom: insets.bottom + 14 }]}>{footer}</View>}
    </KeyboardAvoidingView>
  );
}

const WIDTH = 640;

const useStyles = themedStyles(({ colors }) => ({
  screen: { flex: 1, backgroundColor: colors.canvas },
  fill: { flex: 1 },
  content: { gap: 20, paddingHorizontal: 20, width: "100%", maxWidth: WIDTH, alignSelf: "center" },
  footer: {
    gap: 10,
    paddingHorizontal: 20,
    paddingTop: 14,
    borderTopWidth: 1,
    borderColor: colors.border,
    backgroundColor: colors.card,
  },
}));
