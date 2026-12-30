"use client";

import {
  createUnit,
  DEFAULT_UNIT_COLOR,
  imageUrl,
  removeUnitImage,
  replaceUnitImage,
  updateUnit,
  type Unit,
} from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useId, useState } from "react";
import { toast } from "sonner";
import { AddressFields, readAddress } from "@/components/address-fields";
import { FormError, MaskedField, text, TextField } from "@/components/form";
import { PROFILE_KEY } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogFooter, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import { Label } from "@/components/ui/label";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { ImageFileButton, ImagePreview, useUnitImages } from "@/components/unit-image";
import { TIME_ZONES } from "@/lib/labels";
import { toProblem } from "@/lib/problem";
import { UNIT_IMAGES_KEY } from "@/lib/unit-image";
import { ColorPicker } from "./color-picker";

export function UnitDialog({ unit, onClose }: { unit: Unit | undefined; onClose: () => void }) {
  const queryClient = useQueryClient();
  const id = useId();
  const [timeZone, setTimeZone] = useState(unit?.timeZone ?? "America/Sao_Paulo");
  const [color, setColor] = useState(unit?.color ?? DEFAULT_UNIT_COLOR);
  const zones = { ...(timeZone in TIME_ZONES ? {} : { [timeZone]: timeZone }), ...TIME_ZONES };

  const images = useUnitImages();
  const saved = images.data?.find((image) => unit && image.unitId === unit.id);
  /** Ausente enquanto a imagem não muda, e nula quando vai ser removida. Só vale depois de salvar. */
  const [chosen, setChosen] = useState<{ file: File; url: string } | null>();
  const imageShown = chosen === undefined ? saved && imageUrl(saved) : chosen?.url;
  const imageName = unit?.name ?? "nova unidade";

  /** Os dados da unidade já estão salvos, então uma falha aqui só avisa. */
  async function saveImage(unitId: string) {
    try {
      if (chosen) await replaceUnitImage({ query: { unitId }, body: { file: chosen.file }, throwOnError: true });
      else if (chosen === null && saved) await removeUnitImage({ path: { id: saved.id }, throwOnError: true });
    } catch (error) {
      toast.error(`A imagem não foi salva. ${toProblem(error).detail}`);
    }
  }

  const mutation = useMutation({
    mutationFn: async (form: FormData) => {
      const optional = (name: string) => text(form, name) || undefined;
      const body = {
        name: text(form, "name"),
        timeZone,
        color,
        address: readAddress(form),
      };
      if (unit) {
        await updateUnit({
          path: { id: unit.id },
          body: { ...body, phone: text(form, "phone"), version: unit.version },
          throwOnError: true,
        });
        await saveImage(unit.id);
      } else {
        const created = await createUnit({ body: { ...body, phone: optional("phone") }, throwOnError: true });
        await saveImage(created.data.id);
      }
    },
    onSuccess: () => {
      toast.success(unit ? "Unidade salva" : "Unidade criada");
      onClose();
    },
    onSettled: async () => {
      await queryClient.invalidateQueries({ queryKey: ["units"] });
      await queryClient.invalidateQueries({ queryKey: PROFILE_KEY });
      await queryClient.invalidateQueries({ queryKey: UNIT_IMAGES_KEY });
    },
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto sm:max-w-xl" aria-describedby={undefined}>
        <DialogHeader>
          <DialogTitle>{unit ? `Editar ${unit.name}` : "Nova unidade"}</DialogTitle>
        </DialogHeader>
        <form
          method="post"
          className="grid gap-4 sm:grid-cols-6"
          onSubmit={(event) => {
            event.preventDefault();
            mutation.mutate(new FormData(event.currentTarget));
          }}
        >
          {mutation.isError && (
            <div className="sm:col-span-6">
              <FormError error={mutation.error} />
            </div>
          )}
          <TextField
            className="sm:col-span-4"
            label="Nome"
            name="name"
            defaultValue={unit?.name}
            maxLength={120}
            required
            error={mutation.error}
          />
          <MaskedField
            className="sm:col-span-2"
            label="Telefone"
            name="phone"
            format="phone"
            defaultValue={unit?.phone}
            error={mutation.error}
          />
          <div className="sm:col-span-6">
            <Label htmlFor={`${id}-zone`} className="mb-1.5">
              Fuso horário
            </Label>
            <Select value={timeZone} onValueChange={setTimeZone}>
              <SelectTrigger id={`${id}-zone`} className="w-full">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                {Object.entries(zones).map(([zone, label]) => (
                  <SelectItem key={zone} value={zone}>
                    {label}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
          </div>
          <AddressFields address={unit?.address} error={mutation.error} />
          <ColorPicker value={color} onChange={setColor} />
          <fieldset className="sm:col-span-6">
            <legend className="mb-1.5 text-sm font-medium">Imagem</legend>
            <div className="flex flex-wrap items-center gap-3">
              <ImagePreview name={imageName} url={imageShown} />
              <ImageFileButton
                name={imageName}
                replacing={!!imageShown}
                disabled={mutation.isPending}
                onChoose={(file) => setChosen({ file, url: URL.createObjectURL(file) })}
              />
              {imageShown && (
                <Button type="button" variant="ghost" disabled={mutation.isPending} onClick={() => setChosen(null)}>
                  Remover <span className="sr-only">imagem de {imageName}</span>
                </Button>
              )}
            </div>
            <p className="mt-1.5 text-sm text-muted-foreground">
              A equipe da unidade vê esta imagem no topo e esmaecida no fundo. Prefira PNG com fundo transparente.
            </p>
          </fieldset>
          <DialogFooter className="sm:col-span-6">
            <Button type="button" variant="outline" onClick={onClose}>
              Cancelar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              {unit ? "Salvar unidade" : "Criar unidade"}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
