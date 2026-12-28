"use client";

import {
  changeOnlineBookingSetting,
  listOnlineBookingSettings,
  type OnlineBookingSetting,
} from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useId, useState } from "react";
import { toast } from "sonner";
import { FormError, text, TextField } from "@/components/form";
import { LoadError } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Label } from "@/components/ui/label";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { Skeleton } from "@/components/ui/skeleton";

const KEY = ["online-booking-settings"];

export function OnlineBookingDialog({ onClose }: { onClose: () => void }) {
  const settings = useQuery({
    queryKey: KEY,
    queryFn: async () => (await listOnlineBookingSettings({ throwOnError: true })).data,
    staleTime: 0,
  });
  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] grid-cols-1 overflow-y-auto">
        <DialogHeader>
          <DialogTitle>Marcação pelo aplicativo</DialogTitle>
          <DialogDescription>
            O horário que o cliente pede fica guardado até a recepção confirmar. Para tirar um serviço do aplicativo,
            edite o serviço.
          </DialogDescription>
        </DialogHeader>
        {settings.isError ? (
          <LoadError error={settings.error} onRetry={() => settings.refetch()} />
        ) : !settings.data || settings.isFetching ? (
          <Skeleton className="h-48 w-full" />
        ) : (
          <Settings settings={settings.data} onClose={onClose} />
        )}
      </DialogContent>
    </Dialog>
  );
}

function Settings({ settings, onClose }: { settings: OnlineBookingSetting[]; onClose: () => void }) {
  const { unit } = useSession();
  const id = useId();
  const [unitId, setUnitId] = useState(unit?.id);
  const current = settings.find((setting) => setting.unit.id === unitId) ?? settings[0];
  if (!current) return <p className="text-muted-foreground">Você não configura nenhuma unidade ativa.</p>;
  return (
    <>
      {settings.length > 1 && (
        <div>
          <Label htmlFor={id} className="mb-1.5">
            Unidade
          </Label>
          <Select value={current.unit.id} onValueChange={setUnitId}>
            <SelectTrigger id={id} className="w-full">
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              {settings.map((setting) => (
                <SelectItem key={setting.unit.id} value={setting.unit.id}>
                  {setting.unit.name}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
        </div>
      )}
      <SettingForm key={current.unit.id} setting={current} onClose={onClose} />
    </>
  );
}

function SettingForm({ setting, onClose }: { setting: OnlineBookingSetting; onClose: () => void }) {
  const id = useId();
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: async (form: FormData) =>
      changeOnlineBookingSetting({
        path: { unitId: setting.unit.id },
        body: {
          enabled: form.has("enabled"),
          leadHours: Number(text(form, "leadHours")),
          daysAhead: Number(text(form, "daysAhead")),
        },
        throwOnError: true,
      }),
    onSuccess: () => {
      toast.success("Marcação pelo aplicativo salva");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: KEY }),
  });
  return (
    <form
      method="post"
      autoComplete="off"
      className="grid gap-4"
      onSubmit={(event) => {
        event.preventDefault();
        mutation.mutate(new FormData(event.currentTarget));
      }}
    >
      <div className="flex items-center gap-2">
        <Checkbox id={id} name="enabled" defaultChecked={setting.enabled} />
        <Label htmlFor={id}>Os clientes marcam nesta unidade pelo aplicativo</Label>
      </div>
      <TextField
        label="Antecedência mínima, em horas"
        name="leadHours"
        type="number"
        min={0}
        max={168}
        hint="Tempo para a recepção responder antes do horário"
        defaultValue={setting.leadHours}
        required
        error={mutation.error}
      />
      <TextField
        label="Agenda aberta, em dias a partir de hoje"
        name="daysAhead"
        type="number"
        min={1}
        max={365}
        defaultValue={setting.daysAhead}
        required
        error={mutation.error}
      />
      <FormError error={mutation.error} />
      <DialogFooter>
        <Button type="button" variant="outline" onClick={onClose}>
          Voltar
        </Button>
        <Button type="submit" disabled={mutation.isPending}>
          Salvar
        </Button>
      </DialogFooter>
    </form>
  );
}
