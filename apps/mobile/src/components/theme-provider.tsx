import { findColor } from "@agendamento-estetica/api-client";
import { createContext, use, type ReactNode } from "react";
import { StyleSheet, type ImageStyle, type TextStyle, type ViewStyle } from "react-native";
import { DEFAULT_THEME, themeOf, type Theme } from "@/theme";
import { useCurrentUnit } from "./current-unit";

const ThemeContext = createContext<Theme>(DEFAULT_THEME);

export const useTheme = () => use(ThemeContext);

/** Os tons da unidade atual. Fora dele, como na tela de entrada, vale o roxo padrão. */
export function ThemeProvider({ children }: { children: ReactNode }) {
  const { unit, units, loading } = useCurrentUnit();
  // Espera a primeira leitura, para a tela não abrir roxa e mudar de cor em seguida.
  if (loading) return null;
  return <ThemeContext value={themeOf(findColor(unit, units))}>{children}</ThemeContext>;
}

/** Estilos que dependem da cor da unidade. São montados uma vez para cada cor. */
export function themedStyles<T extends Record<string, ViewStyle | TextStyle | ImageStyle>>(create: (theme: Theme) => T) {
  const byTheme = new Map<Theme, T>();
  return function useStyles(): T {
    const theme = useTheme();
    const styles = byTheme.get(theme) ?? StyleSheet.create(create(theme));
    byTheme.set(theme, styles);
    return styles;
  };
}
