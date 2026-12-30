import { UNIT_COLORS, type UnitColor } from "@agendamento-estetica/api-client";

/** Troca os tons da página inteira, inclusive das janelas. O tema claro ou escuro é decidido no CSS. */
export function applyUnitColor(color: UnitColor) {
  const { hue, chroma, lightness } = UNIT_COLORS[color];
  const root = document.documentElement;
  root.dataset.unitColor = color;
  root.style.setProperty("--brand-hue", String(hue));
  root.style.setProperty("--brand-chroma", String(chroma));
  root.style.setProperty("--brand-lightness", String(lightness));
}

/** Volta ao roxo do CSS, como na tela de entrada. */
export function clearUnitColor() {
  const root = document.documentElement;
  delete root.dataset.unitColor;
  for (const name of ["hue", "chroma", "lightness"]) root.style.removeProperty(`--brand-${name}`);
}

/** A amostra tem o mesmo tom dos botões no tema claro. */
export function swatch(color: UnitColor): string {
  const { hue, chroma, lightness } = UNIT_COLORS[color];
  return `oklch(${lightness} ${0.12 * chroma} ${hue})`;
}
