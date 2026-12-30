import type { UnitImage, UnitSummary } from "./generated";

/** O endereço muda a cada troca, então a imagem pode ficar guardada no aparelho. */
export const imageUrl = (image: UnitImage) => `/api/v1/unit-images/${image.id}`;

/** A imagem da unidade escolhida ou, sem ela, a da empresa. Com uma unidade só, vale a dela mesmo sem escolher. */
export function findImage(images: UnitImage[], unit: UnitSummary | undefined, units: UnitSummary[]) {
  const company = images.find((image) => !image.unitId);
  const shown = unit ?? (company || units.length !== 1 ? undefined : units[0]);
  return images.find((image) => shown && image.unitId === shown.id) ?? company;
}
