import type { ReactNode } from "react";
import { Modal, Pressable, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { Button } from "./button";
import { FormError } from "./feedback";
import { Text } from "./text";
import { themedStyles } from "./theme-provider";

/** Pergunta antes de uma ação difícil de desfazer. */
export function Confirm({
  open,
  title,
  message,
  action,
  variant = "danger",
  busy,
  error,
  onConfirm,
  onClose,
  children,
}: {
  open: boolean;
  title: string;
  message: string;
  action: string;
  variant?: "danger" | "primary";
  busy: boolean;
  error: unknown;
  onConfirm: () => void;
  onClose: () => void;
  children?: ReactNode;
}) {
  const styles = useStyles();
  const insets = useSafeAreaInsets();
  return (
    <Modal visible={open} transparent animationType="fade" onRequestClose={onClose}>
      <Pressable style={styles.backdrop} accessibilityLabel="Fechar" onPress={onClose} />
      <View style={[styles.sheet, { paddingBottom: insets.bottom + 20 }]}>
        <Text variant="heading">{title}</Text>
        <Text>{message}</Text>
        {children}
        <FormError error={error} />
        <Button variant={variant} busy={busy} onPress={onConfirm}>
          {action}
        </Button>
        <Button variant="outline" disabled={busy} onPress={onClose}>
          Voltar
        </Button>
      </View>
    </Modal>
  );
}

const useStyles = themedStyles(({ colors }) => ({
  backdrop: { flex: 1, backgroundColor: "rgba(50, 32, 44, 0.5)" },
  sheet: {
    backgroundColor: colors.card,
    borderTopLeftRadius: 20,
    borderTopRightRadius: 20,
    padding: 20,
    gap: 14,
  },
}));
