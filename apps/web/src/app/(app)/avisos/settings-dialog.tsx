"use client";

import {
  changeNotificationSetting,
  listNotificationSettings,
  type NotificationSetting,
} from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useId, useState } from "react";
import { toast } from "sonner";
import { CheckboxGroup, FormError, text, TextField } from "@/components/form";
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
import { NOTIFICATION_LABELS, type NotificationType } from "@/lib/notifications";

const TYPES = Object.keys(NOTIFICATION_LABELS) as NotificationType[];

export function SettingsDialog({ onClose }: { onClose: () => void }) {
  const settings = useQuery({
    queryKey: ["notification-settings"],
    queryFn: async () => (await listNotificationSettings({ throwOnError: true })).data,
    staleTime: 0,
  });
  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] grid-cols-1 overflow-y-auto">
        <DialogHeader>
          <DialogTitle>Configurar avisos</DialogTitle>
          <DialogDescription>
            As mudanças valem para os próximos avisos. Lembretes e cobranças só saem das 8h às 20h.
          </DialogDescription>
        </DialogHeader>
        {settings.isError ? (
          <LoadError error={settings.error} onRetry={() => settings.refetch()} />
        ) : !settings.data || settings.isFetching ? (
          <Skeleton className="h-64 w-full" />
        ) : (
          <Settings settings={settings.data} onClose={onClose} />
        )}
      </DialogContent>
    </Dialog>
  );
}

function Settings({ settings, onClose }: { settings: NotificationSetting[]; onClose: () => void }) {
  const { unit } = useSession();
  const id = useId();
  const [unitId, setUnitId] = useState(unit?.id);
  const current = settings.find((setting) => setting.unit.id === unitId) ?? settings[0];
  if (!current) return <p className="text-muted-foreground">Você não configura os avisos de nenhuma unidade ativa.</p>;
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

function SettingForm({ setting, onClose }: { setting: NotificationSetting; onClose: () => void }) {
  const id = useId();
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: async (form: FormData) => {
      const enabled = new Set(form.getAll("types"));
      return changeNotificationSetting({
        path: { unitId: setting.unit.id },
        body: {
          appEnabled: form.has("appEnabled"),
          emailEnabled: form.has("emailEnabled"),
          whatsappEnabled: form.has("whatsappEnabled"),
          reminderHours: Number(text(form, "reminderHours")),
          packageDays: Number(text(form, "packageDays")),
          disabledTypes: TYPES.filter((type) => !enabled.has(type)),
        },
        throwOnError: true,
      });
    },
    onSuccess: () => {
      toast.success("Avisos configurados");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["notification-settings"] }),
  });
  const canToggleEmail = setting.emailConfigured || setting.emailEnabled;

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
      <div>
        <div className="flex items-center gap-2">
          <Checkbox
            id={`${id}-app`}
            name="appEnabled"
            defaultChecked={setting.appEnabled}
            disabled={!setting.appConfigured && !setting.appEnabled}
            aria-describedby={`${id}-app-hint`}
          />
          <Label htmlFor={`${id}-app`}>Enviar os avisos pelo aplicativo</Label>
        </div>
        <p id={`${id}-app-hint`} className="mt-1 text-sm text-muted-foreground">
          {setting.appConfigured
            ? "Vai para os clientes que ativaram os avisos no celular, sem custo por mensagem."
            : "O servidor ainda não tem os avisos do aplicativo configurados."}
        </p>
      </div>
      <div>
        <div className="flex items-center gap-2">
          <Checkbox
            id={`${id}-whatsapp`}
            name="whatsappEnabled"
            defaultChecked={setting.whatsappEnabled}
            disabled={!setting.whatsappConfigured && !setting.whatsappEnabled}
            aria-describedby={`${id}-whatsapp-hint`}
          />
          <Label htmlFor={`${id}-whatsapp`}>Enviar os avisos pelo WhatsApp</Label>
        </div>
        <p id={`${id}-whatsapp-hint`} className="mt-1 text-sm text-muted-foreground">
          {setting.whatsappConfigured
            ? "Vai para os clientes que aceitaram receber e não foram avisados pelo aplicativo. A Meta cobra por mensagem."
            : "O servidor ainda não tem o WhatsApp configurado."}
        </p>
      </div>
      <div>
        <div className="flex items-center gap-2">
          <Checkbox
            id={`${id}-email`}
            name="emailEnabled"
            defaultChecked={setting.emailEnabled}
            disabled={!canToggleEmail}
            aria-describedby={`${id}-email-hint`}
          />
          <Label htmlFor={`${id}-email`}>Enviar os avisos por e-mail</Label>
        </div>
        <p id={`${id}-email-hint`} className="mt-1 text-sm text-muted-foreground">
          {setting.emailConfigured
            ? "Vai para os clientes que têm e-mail no cadastro. Só sai por e-mail o que não sair pelos outros envios ligados."
            : "O servidor ainda não tem um serviço de e-mail. Até lá, os avisos ficam só neste histórico."}
        </p>
      </div>
      <CheckboxGroup
        label="O que avisar"
        name="types"
        options={TYPES.map((type) => ({ value: type, label: NOTIFICATION_LABELS[type] }))}
        selected={new Set(TYPES.filter((type) => !setting.disabledTypes.includes(type)))}
        empty=""
      />
      <TextField
        label="Lembrar do horário, em horas antes"
        name="reminderHours"
        type="number"
        min={1}
        max={168}
        defaultValue={setting.reminderHours}
        required
        error={mutation.error}
      />
      <TextField
        label="Avisar do pacote, em dias antes de vencer"
        name="packageDays"
        type="number"
        min={1}
        max={90}
        defaultValue={setting.packageDays}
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
