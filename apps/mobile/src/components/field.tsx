import { useState } from "react";
import { TextInput, View, type TextInputProps } from "react-native";
import { fonts, radius, TOUCH } from "@/theme";
import { Text } from "./text";
import { themedStyles, useTheme } from "./theme-provider";

export function Field({
  label,
  hint,
  error,
  style,
  ...props
}: TextInputProps & { label: string; hint?: string; error?: string }) {
  const styles = useStyles();
  const { colors } = useTheme();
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

const useStyles = themedStyles(({ colors }) => ({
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
}));
