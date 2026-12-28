"use client";

import { listPackageTemplates, sellPackage } from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { toast } from "sonner";
import { ClientPicker } from "@/components/client-picker";
import { FormError, SelectField, text } from "@/components/form";
import { LoadError } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Skeleton } from "@/components/ui/skeleton";
import { can, canInUnit } from "@/lib/access";
import { formatMoney } from "@/lib/format";
import { describeTemplate } from "@/lib/packages";

/** Depois da venda, abre a conta para registrar o pagamento. */
export function SellDialog({
  clientId: knownClient,
  templateId: knownTemplate,
  onClose,
}: {
  clientId?: string;
  templateId?: string;
  onClose: () => void;
}) {
  const { profile, unit } = useSession();
  const router = useRouter();
  const queryClient = useQueryClient();
  const [requestId] = useState(() => crypto.randomUUID());
  const [clientId, setClientId] = useState(knownClient);
  const [templateId, setTemplateId] = useState(knownTemplate);
  const templates = useQuery({
    queryKey: ["packages", "templates"],
    queryFn: async () => (await listPackageTemplates({ throwOnError: true })).data,
  });
  const units = profile.units.filter(({ id }) => canInUnit(profile, "package:sell", id));
  const sellable = templates.data?.filter((template) => template.sellable) ?? [];
  const template = sellable.find(({ id }) => id === templateId);
  const mutation = useMutation({
    mutationFn: async (form: FormData) =>
      (
        await sellPackage({
          body: {
            requestId,
            clientId: clientId!,
            templateId: text(form, "templateId"),
            unitId: units.length === 1 ? units[0]!.id : text(form, "unitId"),
          },
          throwOnError: true,
        })
      ).data,
    onSuccess: ({ clientPackage }) => {
      toast.success("Pacote vendido");
      onClose();
      router.push(can(profile, "sale:read") ? `/contas/${clientPackage.saleId}` : `/pacotes/${clientPackage.id}`);
    },
    onSettled: () => {
      queryClient.invalidateQueries({ queryKey: ["packages"] });
      queryClient.invalidateQueries({ queryKey: ["sales"] });
    },
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>Vender pacote</DialogTitle>
          <DialogDescription>
            Para usar a primeira sessão hoje, venda antes de registrar a chegada do cliente.
          </DialogDescription>
        </DialogHeader>
        {templates.isError ? (
          <LoadError error={templates.error} onRetry={() => templates.refetch()} />
        ) : !templates.data ? (
          <Skeleton className="h-64 w-full" />
        ) : sellable.length === 0 ? (
          <p className="text-muted-foreground">Nenhum pacote ativo. Cadastre um em Pacotes oferecidos.</p>
        ) : (
        <form
          method="post"
          autoComplete="off"
          className="grid grid-cols-1 gap-4"
          onSubmit={(event) => {
            event.preventDefault();
            mutation.mutate(new FormData(event.currentTarget));
          }}
        >
          {!knownClient && <ClientPicker clientId={clientId} onChange={setClientId} />}
          <SelectField
            label="Pacote"
            name="templateId"
            placeholder="Escolha"
            required
            defaultValue={template?.id}
            onValueChange={setTemplateId}
            options={sellable.map(({ id, name }) => ({ value: id, label: name }))}
            error={mutation.error}
          />
          {template && (
            <div className="rounded-md bg-muted p-3 text-sm">
              <p>{describeTemplate(template.items)}</p>
              <p className="tabular-nums">
                {formatMoney(template.price)}, com validade de {template.validityDays} dias
              </p>
            </div>
          )}
          {units.length > 1 && (
            <SelectField
              label="Unidade que recebe o pagamento"
              name="unitId"
              placeholder="Escolha"
              required
              defaultValue={units.find(({ id }) => id === unit?.id)?.id}
              options={units.map(({ id, name }) => ({ value: id, label: name }))}
              error={mutation.error}
            />
          )}
          <FormError error={mutation.error} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Cancelar
            </Button>
            <Button type="submit" disabled={mutation.isPending || !clientId}>
              Vender
            </Button>
          </DialogFooter>
        </form>
        )}
      </DialogContent>
    </Dialog>
  );
}
