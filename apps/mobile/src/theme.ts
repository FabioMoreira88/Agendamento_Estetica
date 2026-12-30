/** As mesmas cores do sistema web. */
export const colors = {
  text: "#192837",
  muted: "#536371",
  canvas: "#f0f8fe",
  card: "#ffffff",
  primary: "#0268a5",
  onPrimary: "#f9fcfe",
  secondary: "#def0fd",
  onSecondary: "#0e456f",
  border: "#d5e2eb",
  input: "#bdcdda",
  danger: "#c22826",
  success: "#1f744f",
  warning: "#915c08",
} as const;

/** A cor de cada assunto, igual à das divisões do menu na web. */
export const tones = {
  care: { color: "#0268a5", background: "#d6ebfc" },
  money: { color: "#1a6b49", background: "#e0efe7" },
  results: { color: "#02717a", background: "#d9f0f3" },
  team: { color: "#8a5312", background: "#f3eadf" },
  admin: { color: "#475b80", background: "#e4eaf5" },
} as const;

export const fonts = {
  regular: "Figtree_400Regular",
  medium: "Figtree_500Medium",
  semibold: "Figtree_600SemiBold",
} as const;

export const radius = 12;

/** Altura mínima de tudo o que se toca. */
export const TOUCH = 48;
