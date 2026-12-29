"use client";

import { listUnitImages } from "@agendamento-estetica/api-client";
import { useQuery } from "@tanstack/react-query";
import { ImageIcon, Upload } from "lucide-react";
import { useRef } from "react";
import { toast } from "sonner";
import { useSession } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import { isAdministrator } from "@/lib/access";
import { findImage, imageUrl, toPng, UNIT_IMAGES_KEY } from "@/lib/unit-image";
import { cn } from "@/lib/utils";

export function useUnitImages() {
  return useQuery({
    queryKey: UNIT_IMAGES_KEY,
    queryFn: async () => (await listUnitImages({ throwOnError: true })).data,
  });
}

/** O administrador cuida da empresa inteira, então a página dele fica sem a marca de uma unidade. */
function useCurrentImage() {
  const { unit, profile } = useSession();
  const images = useUnitImages().data ?? [];
  const image = isAdministrator(profile) ? undefined : findImage(images, unit, profile.units);
  return image && imageUrl(image);
}

/** Ao lado do nome da unidade, que já diz o que a imagem representa. No tema escuro, o branco atrás mantém o logotipo legível. */
export function HeaderImage() {
  const url = useCurrentImage();
  // eslint-disable-next-line @next/next/no-img-element -- a API já entrega a imagem no tamanho certo
  return url ? <img src={url} alt="" className="h-10 w-auto max-w-28 shrink-0 object-contain dark:rounded-md dark:bg-white dark:p-1" /> : null;
}

/** Só decoração: fica atrás do conteúdo e não aparece na impressão. */
export function BackgroundImage() {
  const url = useCurrentImage();
  if (!url) return null;
  return (
    <div
      aria-hidden
      className="pointer-events-none fixed inset-x-0 top-14 bottom-0 bg-size-[min(80%,36rem)] bg-center bg-no-repeat opacity-10 dark:opacity-15 lg:left-60 print:hidden"
      style={{ backgroundImage: `url("${url}")` }}
    />
  );
}

/** O arquivo volta já convertido em PNG. O aviso de arquivo inválido sai daqui. */
export function ImageFileButton({
  name,
  replacing,
  disabled,
  onChoose,
}: {
  name: string;
  replacing: boolean;
  disabled: boolean;
  onChoose: (file: File) => void;
}) {
  const input = useRef<HTMLInputElement>(null);

  async function choose(chosen: File) {
    const file = await toPng(chosen).catch(() => undefined);
    if (file) onChoose(file);
    else toast.error("Não foi possível abrir este arquivo. Escolha uma imagem PNG, JPG ou WebP.");
  }

  return (
    <>
      <input
        ref={input}
        type="file"
        accept="image/png,image/jpeg,image/webp"
        aria-label={`Arquivo da imagem de ${name}`}
        className="hidden"
        onChange={(event) => {
          const file = event.target.files?.[0];
          // Limpa a escolha, para que o mesmo arquivo possa ser enviado de novo.
          event.target.value = "";
          if (file) void choose(file);
        }}
      />
      <Button type="button" variant="outline" disabled={disabled} onClick={() => input.current?.click()}>
        <Upload /> {replacing ? "Trocar imagem" : "Enviar imagem"}
        <span className="sr-only"> de {name}</span>
      </Button>
    </>
  );
}

export function ImagePreview({ name, url }: { name: string; url: string | undefined }) {
  return (
    <div
      className={cn(
        "flex h-16 w-24 shrink-0 items-center justify-center rounded-md border bg-background p-1",
        url && "dark:bg-white dark:text-black",
      )}
    >
      {url ? (
        // eslint-disable-next-line @next/next/no-img-element -- a API já entrega a imagem no tamanho certo
        <img src={url} alt={`Imagem de ${name}`} className="max-h-full max-w-full object-contain" />
      ) : (
        <ImageIcon className="size-6 text-muted-foreground" aria-hidden />
      )}
    </div>
  );
}
