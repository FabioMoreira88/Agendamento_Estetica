import type { UnitSummary } from "./generated";

export type UnitColor = UnitSummary["color"];

export const DEFAULT_UNIT_COLOR: UnitColor = "PURPLE";

/**
 * As cores que uma unidade pode ter, na ordem em que aparecem para escolher. Matiz e luminosidade são do OKLCH, e
 * `chroma` multiplica a saturação do roxo, porque nem toda cor chega a tons tão vivos. A web e o aplicativo montam os
 * tons a partir daqui, então uma cor nova só precisa entrar nesta lista e na API.
 */
export const UNIT_COLORS: Record<UnitColor, { label: string; hue: number; chroma: number; lightness: number }> = {
  PURPLE: { label: "Roxo", hue: 350, chroma: 1, lightness: 0.42 },
  LILAC: { label: "Lilás", hue: 300, chroma: 1, lightness: 0.5 },
  PINK: { label: "Rosa", hue: 5, chroma: 1.35, lightness: 0.54 },
  GOLD: { label: "Dourado", hue: 75, chroma: 0.85, lightness: 0.5 },
  GREEN: { label: "Verde", hue: 155, chroma: 0.85, lightness: 0.48 },
  TURQUOISE: { label: "Turquesa", hue: 200, chroma: 0.68, lightness: 0.5 },
  BLUE: { label: "Azul", hue: 245, chroma: 1.03, lightness: 0.5 },
  GRAPHITE: { label: "Grafite", hue: 260, chroma: 0.2, lightness: 0.4 },
};

/** A cor da unidade escolhida. Com uma unidade só, vale a dela mesmo sem escolher, como na imagem. */
export function findColor(unit: UnitSummary | undefined, units: UnitSummary[]): UnitColor {
  return (unit ?? (units.length === 1 ? units[0] : undefined))?.color ?? DEFAULT_UNIT_COLOR;
}
