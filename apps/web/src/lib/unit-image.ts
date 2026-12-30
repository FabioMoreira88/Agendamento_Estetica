export const UNIT_IMAGES_KEY = ["unit-images"];

const MAX_SIDE = 600;

/** Diminui e converte para PNG no navegador. Uma foto do celular perde também o local em que foi tirada. */
export async function toPng(file: File): Promise<File> {
  const bitmap = await createImageBitmap(file);
  const scale = Math.min(1, MAX_SIDE / Math.max(bitmap.width, bitmap.height));
  const canvas = document.createElement("canvas");
  canvas.width = Math.max(1, Math.round(bitmap.width * scale));
  canvas.height = Math.max(1, Math.round(bitmap.height * scale));
  const context = canvas.getContext("2d");
  if (!context) throw new Error("Este navegador não consegue preparar a imagem.");
  context.imageSmoothingQuality = "high";
  context.drawImage(bitmap, 0, 0, canvas.width, canvas.height);
  bitmap.close();
  const png = await new Promise<Blob | null>((resolve) => canvas.toBlob(resolve, "image/png"));
  if (!png) throw new Error("Este navegador não consegue preparar a imagem.");
  return new File([png], "imagem.png", { type: "image/png" });
}
