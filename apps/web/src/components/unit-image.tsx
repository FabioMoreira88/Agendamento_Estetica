"use client";

import { listUnitImages } from "@agendamento-estetica/api-client";
import { useQuery } from "@tanstack/react-query";
import { useSession } from "@/components/session-provider";
import { findImage, imageUrl, UNIT_IMAGES_KEY } from "@/lib/unit-image";

export function useUnitImages() {
  return useQuery({
    queryKey: UNIT_IMAGES_KEY,
    queryFn: async () => (await listUnitImages({ throwOnError: true })).data,
  });
}

function useCurrentImage() {
  const { unit, profile } = useSession();
  const image = findImage(useUnitImages().data ?? [], unit, profile.units);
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
