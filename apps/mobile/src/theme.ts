/** As mesmas cores do sistema web. */
export const colors = {
  text: "#32202c",
  muted: "#705d69",
  canvas: "#faf5f8",
  card: "#ffffff",
  primary: "#7a2b56",
  onPrimary: "#fefbfd",
  secondary: "#f6ebf1",
  onSecondary: "#5f2644",
  border: "#e7dee4",
  input: "#d6c9d1",
  danger: "#c22826",
  success: "#1f744f",
  warning: "#915c08",
} as const;

/** A cor de cada assunto, igual à das divisões do menu na web. */
export const tones = {
  care: { color: "#9a2a68", background: "#f5e3ec" },
  money: { color: "#1a6b49", background: "#e0efe7" },
  results: { color: "#1f609f", background: "#e1ebf5" },
  team: { color: "#8a5312", background: "#f3eadf" },
  admin: { color: "#6646a3", background: "#ece6f6" },
} as const;

export const fonts = {
  regular: "Figtree_400Regular",
  medium: "Figtree_500Medium",
  semibold: "Figtree_600SemiBold",
} as const;

export const radius = 12;

/** Altura mínima de tudo o que se toca. */
export const TOUCH = 48;
