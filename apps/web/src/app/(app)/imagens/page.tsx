"use client";

import { removeUnitImage, replaceUnitImage, type UnitImage } from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { ImageIcon, Upload } from "lucide-react";
import { useRef } from "react";
import { toast } from "sonner";
import { LoadError, PageHeader, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { useUnitImages } from "@/components/unit-image";
import { toProblem } from "@/lib/problem";
import { imageUrl, toPng, UNIT_IMAGES_KEY } from "@/lib/unit-image";
import { cn } from "@/lib/utils";

export default function ImagesPage() {
  return (
    <RequirePermission permission="unit:manage">
      <PageHeader
        title="Imagens"
        description="A imagem aparece no topo, ao lado do nome da unidade, e esmaecida no fundo das páginas. Prefira o logotipo em PNG com fundo transparente."
      />
      <Images />
    </RequirePermission>
  );
}

function Images() {
  const { profile } = useSession();
  const images = useUnitImages();
  if (images.isError) return <LoadError error={images.error} onRetry={() => images.refetch()} />;
  if (!images.data) return <Skeleton className="h-64 w-full" />;

  return (
    <ul className="divide-y rounded-lg border bg-card">
      <ImageRow
        name="Empresa"
        hint="Vale para as unidades sem imagem própria"
        image={images.data.find((image) => !image.unitId)}
      />
      {profile.units.map((unit) => (
        <ImageRow
          key={unit.id}
          name={unit.name}
          unitId={unit.id}
          image={images.data.find((image) => image.unitId === unit.id)}
        />
      ))}
    </ul>
  );
}

function ImageRow({ name, hint, unitId, image }: { name: string; hint?: string; unitId?: string; image?: UnitImage }) {
  const queryClient = useQueryClient();
  const input = useRef<HTMLInputElement>(null);
  const refresh = () => queryClient.invalidateQueries({ queryKey: UNIT_IMAGES_KEY });
  const upload = useMutation({
    mutationFn: async (chosen: File) => {
      const file = await toPng(chosen).catch(() => undefined);
      if (!file) return false;
      await replaceUnitImage({ query: { unitId }, body: { file }, throwOnError: true });
      return true;
    },
    onSuccess: (sent) =>
      sent ? toast.success("Imagem salva") : toast.error("Não foi possível abrir este arquivo. Escolha uma imagem PNG, JPG ou WebP."),
    onError: (error) => toast.error(toProblem(error).detail),
    onSettled: refresh,
  });
  const remove = useMutation({
    mutationFn: (id: string) => removeUnitImage({ path: { id }, throwOnError: true }),
    onSuccess: () => toast.success("Imagem removida"),
    onError: (error) => toast.error(toProblem(error).detail),
    onSettled: refresh,
  });
  const busy = upload.isPending || remove.isPending;

  return (
    <li className="flex flex-wrap items-center gap-4 p-4">
      <div
        className={cn(
          "flex h-16 w-24 shrink-0 items-center justify-center rounded-md border bg-background p-1",
          image && "dark:bg-white dark:text-black",
        )}
      >
        {image ? (
          // eslint-disable-next-line @next/next/no-img-element -- a API já entrega a imagem no tamanho certo
          <img src={imageUrl(image)} alt={`Imagem de ${name}`} className="max-h-full max-w-full object-contain" />
        ) : (
          <ImageIcon className="size-6 text-muted-foreground" aria-hidden />
        )}
      </div>
      <div className="min-w-0 flex-1 basis-40">
        <p className="font-medium break-words">{name}</p>
        <p className="text-sm text-muted-foreground">{hint ?? (image ? "Imagem própria" : "Sem imagem própria")}</p>
      </div>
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
          if (file) upload.mutate(file);
        }}
      />
      <div className="flex flex-wrap gap-2">
        <Button variant="outline" disabled={busy} onClick={() => input.current?.click()}>
          <Upload /> {image ? "Trocar imagem" : "Enviar imagem"}
          <span className="sr-only"> de {name}</span>
        </Button>
        {image && (
          <Button variant="ghost" disabled={busy} onClick={() => remove.mutate(image.id)}>
            Remover <span className="sr-only">imagem de {name}</span>
          </Button>
        )}
      </div>
    </li>
  );
}
