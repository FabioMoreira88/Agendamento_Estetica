"use client";

import { imageUrl, removeUnitImage, replaceUnitImage, type UnitImage } from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { LoadError, PageHeader, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { ImageFileButton, ImagePreview, useUnitImages } from "@/components/unit-image";
import { toProblem } from "@/lib/problem";
import { UNIT_IMAGES_KEY } from "@/lib/unit-image";

export default function ImagesPage() {
  return (
    <RequirePermission permission="unit:manage">
      <PageHeader
        title="Imagens"
        description="A imagem aparece no topo e esmaecida no fundo das páginas para a equipe da unidade. Os administradores não a veem. Prefira o logotipo em PNG com fundo transparente."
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
  const refresh = () => queryClient.invalidateQueries({ queryKey: UNIT_IMAGES_KEY });
  const upload = useMutation({
    mutationFn: (file: File) => replaceUnitImage({ query: { unitId }, body: { file }, throwOnError: true }),
    onSuccess: () => toast.success("Imagem salva"),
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
      <ImagePreview name={name} url={image && imageUrl(image)} />
      <div className="min-w-0 flex-1 basis-40">
        <p className="font-medium break-words">{name}</p>
        <p className="text-sm text-muted-foreground">{hint ?? (image ? "Imagem própria" : "Sem imagem própria")}</p>
      </div>
      <div className="flex flex-wrap gap-2">
        <ImageFileButton name={name} replacing={!!image} disabled={busy} onChoose={(file) => upload.mutate(file)} />
        {image && (
          <Button variant="ghost" disabled={busy} onClick={() => remove.mutate(image.id)}>
            Remover <span className="sr-only">imagem de {name}</span>
          </Button>
        )}
      </div>
    </li>
  );
}
