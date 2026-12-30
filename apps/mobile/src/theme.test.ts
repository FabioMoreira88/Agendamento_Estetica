import { UNIT_COLORS, type UnitColor } from "@agendamento-estetica/api-client";
import { describe, expect, it } from "vitest";
import { DEFAULT_THEME, themeOf } from "./theme";

/** O contraste da WCAG, de 1 a 21. Um texto comum precisa de pelo menos 4,5. */
function contrast(one: string, other: string): number {
  const [light = 0, dark = 0] = [one, other].map(luminance).sort((a, b) => b - a);
  return (light + 0.05) / (dark + 0.05);
}

function luminance(hex: string): number {
  const [red = 0, green = 0, blue = 0] = [1, 3, 5].map((start) => {
    const value = parseInt(hex.slice(start, start + 2), 16) / 255;
    return value <= 0.04045 ? value / 12.92 : ((value + 0.055) / 1.055) ** 2.4;
  });
  return 0.2126 * red + 0.7152 * green + 0.0722 * blue;
}

describe("cores da unidade", () => {
  it("o padrão é o roxo", () => {
    expect(DEFAULT_THEME.colors.primary).toBe("#7a2b56");
  });

  it.each(Object.keys(UNIT_COLORS) as UnitColor[])("o texto continua legível em %s", (color) => {
    const { colors, tones } = themeOf(color);
    const pairs = [
      [colors.text, colors.canvas],
      [colors.muted, colors.canvas],
      [colors.muted, colors.secondary],
      [colors.primary, colors.canvas],
      [colors.primary, colors.secondary],
      [colors.onPrimary, colors.primary],
      [colors.onSecondary, colors.secondary],
      [tones.care.color, tones.care.background],
      [colors.text, tones.care.background],
    ] as const;
    for (const [ink, paper] of pairs) expect(contrast(ink, paper)).toBeGreaterThanOrEqual(4.5);
  });
});
