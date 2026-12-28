import { useState } from "react";
import { StyleSheet, TextInput, View, type TextInputProps } from "react-native";
import { colors, fonts, radius, TOUCH } from "@/theme";
import { Text } from "./text";

export function Field({
  label,
  hint,
  error,
  style,
  ...props
}: TextInputProps & { label: string; hint?: string; error?: string }) {
  const [focused, setFocused] = useState(false);
  return (
    <View style={styles.box}>
      <Text variant="strong">{label}</Text>
      <TextInput
        accessibilityLabel={label}
        accessibilityHint={hint}
        placeholderTextColor={colors.muted}
        onFocus={() => setFocused(true)}
        onBlur={() => setFocused(false)}
        style={[
          styles.input,
          props.editable === false && styles.locked,
          { borderColor: error ? colors.danger : focused ? colors.primary : colors.input },
          style,
        ]}
        {...props}
      />
      {(error ?? hint) && (
        <Text variant="small" tone={error ? "danger" : "muted"} accessibilityLiveRegion={error ? "polite" : "none"}>
          {error ?? hint}
        </Text>
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  box: { gap: 6 },
  input: {
    minHeight: TOUCH,
    borderWidth: 1.5,
    borderRadius: radius,
    backgroundColor: colors.card,
    color: colors.text,
    fontFamily: fonts.regular,
    fontSize: 16,
    paddingHorizontal: 14,
    paddingVertical: 10,
  },
  locked: { backgroundColor: colors.canvas, color: colors.muted },
});
