import { DEFAULT_UNIT_COLOR, UNIT_COLORS, type UnitColor } from "@agendamento-estetica/api-client";
import { oklch } from "@/lib/oklch";

/** Os mesmos tons do tema claro da web (globals.css), montados a partir da cor da unidade. */
function buildTheme(color: UnitColor) {
  const { hue, chroma, lightness } = UNIT_COLORS[color];
  const tone = (light: number, saturation: number, shift = 0) => oklch(light, saturation * chroma, hue - shift);
  const colors = {
    text: tone(0.27, 0.035, 10),
    muted: tone(0.5, 0.03, 10),
    canvas: tone(0.975, 0.006, 10),
    card: "#ffffff",
    primary: tone(lightness, 0.12),
    onPrimary: tone(0.99, 0.004, 10),
    secondary: tone(0.95, 0.015, 5),
    onSecondary: tone(0.36, 0.09),
    border: tone(0.91, 0.012, 10),
    input: tone(0.85, 0.018, 10),
    danger: "#c22826",
    success: "#1f744f",
    warning: "#915c08",
  };
  /** A cor de cada assunto, igual à das divisões do menu na web. */
  const tones = {
    care: { color: tone(0.48, 0.15), background: tone(0.93, 0.025) },
    money: { color: "#1a6b49", background: "#e0efe7" },
    results: { color: "#1f609f", background: "#e1ebf5" },
    team: { color: "#8a5312", background: "#f3eadf" },
    admin: { color: "#6646a3", background: "#ece6f6" },
  };
  return { colors, tones };
}

export type Theme = ReturnType<typeof buildTheme>;

const built = new Map<UnitColor, Theme>();

/** Sempre o mesmo objeto para a mesma cor, para os estilos não serem refeitos a cada desenho da tela. */
export function themeOf(color: UnitColor): Theme {
  const theme = built.get(color) ?? buildTheme(color);
  built.set(color, theme);
  return theme;
}

export const DEFAULT_THEME = themeOf(DEFAULT_UNIT_COLOR);

export const fonts = {
  regular: "Figtree_400Regular",
  medium: "Figtree_500Medium",
  semibold: "Figtree_600SemiBold",
} as const;

export const radius = 12;

/** Altura mínima de tudo o que se toca. */
export const TOUCH = 48;
