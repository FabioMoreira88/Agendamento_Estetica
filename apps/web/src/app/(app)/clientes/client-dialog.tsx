"use client";

import { createClient, updateClient, type Client } from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useId } from "react";
import { toast } from "sonner";
import { AddressFields, readAddress } from "@/components/address-fields";
import { FormError, text, TextAreaField, TextField } from "@/components/form";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { Dialog, DialogContent, DialogFooter, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import { Label } from "@/components/ui/label";
import { toProblem } from "@/lib/problem";

/** O que a pessoa já confirmou depois de um aviso. */
type Confirmed = { allowDuplicatePhone: boolean; updateExisting: boolean };

export function ClientDialog({
  client,
  onClose,
  onSaved,
}: {
  client?: Client;
  onClose: () => void;
  onSaved: (client: Client) => void;
}) {
  const id = useId();
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: async ({ form, ...confirmed }: { form: FormData } & Confirmed) => {
      const body = {
        name: text(form, "name"),
        cpf: text(form, "cpf"),
        phone: text(form, "phone"),
        whatsapp: text(form, "whatsapp"),
        email: text(form, "email"),
        birthDate: text(form, "birthDate"),
        preferences: text(form, "preferences"),
        notes: text(form, "notes"),
        whatsappNotices: form.has("whatsappNotices"),
        address: readAddress(form),
        allowDuplicatePhone: confirmed.allowDuplicatePhone,
      };
      if (client) {
        const { data } = await updateClient({
          path: { id: client.id },
          body: { ...body, version: client.version },
          throwOnError: true,
        });
        return data;
      }
      const { data } = await createClient({
        body: {
          ...body,
          phone: body.phone || undefined,
          whatsapp: body.whatsapp || undefined,
          birthDate: body.birthDate || undefined,
          updateExisting: confirmed.updateExisting,
        },
        throwOnError: true,
      });
      return data;
    },
    onSuccess: (saved, { updateExisting }) => {
      toast.success(client ? "Cliente salvo" : updateExisting ? "Cadastro atualizado" : "Cliente cadastrado");
      onSaved(saved);
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["clients"] }),
  });
  const problem = mutation.isError ? toProblem(mutation.error).code : undefined;
  const duplicatePhone = problem === "DUPLICATE_PHONE";
  const duplicateEmail = problem === "DUPLICATE_EMAIL";
  // Quem confirmou o e-mail ainda pode precisar confirmar o telefone, então uma resposta não apaga a outra.
  const confirmed: Confirmed = {
    allowDuplicatePhone: duplicatePhone || !!mutation.variables?.allowDuplicatePhone,
    updateExisting: !client && (duplicateEmail || !!mutation.variables?.updateExisting),
  };

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto sm:max-w-2xl" aria-describedby={undefined}>
        <DialogHeader>
          <DialogTitle>{client ? `Editar ${client.name}` : "Novo cliente"}</DialogTitle>
        </DialogHeader>
        <form
          method="post"
          autoComplete="off"
          className="grid gap-4 sm:grid-cols-6"
          // Mudar os dados depois do aviso pede uma nova conferência.
          onChange={() => (confirmed.allowDuplicatePhone || confirmed.updateExisting) && mutation.reset()}
          onSubmit={(event) => {
            event.preventDefault();
            mutation.mutate({ form: new FormData(event.currentTarget), ...confirmed });
          }}
        >
          <TextField
            className="sm:col-span-4"
            label="Nome"
            name="name"
            defaultValue={client?.name}
            maxLength={120}
            required
            error={mutation.error}
          />
          <TextField
            className="sm:col-span-2"
            label="Data de nascimento"
            name="birthDate"
            type="date"
            defaultValue={client?.birthDate}
            error={mutation.error}
          />
          <TextField
            className="sm:col-span-2"
            label="Telefone"
            name="phone"
            type="tel"
            defaultValue={client?.phone}
            maxLength={20}
            error={mutation.error}
          />
          <TextField
            className="sm:col-span-2"
            label="WhatsApp"
            name="whatsapp"
            type="tel"
            hint="Se for diferente do telefone"
            defaultValue={client?.whatsapp}
            maxLength={20}
            error={mutation.error}
          />
          <TextField
            className="sm:col-span-2"
            label="CPF"
            name="cpf"
            inputMode="numeric"
            hint="Só se for necessário"
            defaultValue={client?.cpf}
            maxLength={14}
            error={mutation.error}
          />
          <div className="sm:col-span-6">
            <div className="flex items-center gap-2">
              <Checkbox
                id={`${id}-notices`}
                name="whatsappNotices"
                defaultChecked={client?.whatsappNotices}
                aria-describedby={`${id}-notices-hint`}
              />
              <Label htmlFor={`${id}-notices`}>Aceita receber avisos pelo WhatsApp</Label>
            </div>
            <p id={`${id}-notices-hint`} className="mt-1 text-sm text-muted-foreground">
              Marque só depois de perguntar ao cliente. Ele pode parar quando quiser, respondendo SAIR.
            </p>
          </div>
          <TextField
            className="sm:col-span-6"
            label="E-mail"
            name="email"
            type="email"
            defaultValue={client?.email}
            maxLength={254}
            error={mutation.error}
          />
          <AddressFields address={client?.address} error={mutation.error} />
          <TextAreaField
            className="sm:col-span-3"
            label="Preferências"
            name="preferences"
            defaultValue={client?.preferences}
            maxLength={2000}
            error={mutation.error}
          />
          <TextAreaField
            className="sm:col-span-3"
            label="Observações"
            name="notes"
            hint="Não registre dados de saúde aqui."
            defaultValue={client?.notes}
            maxLength={2000}
            error={mutation.error}
          />
          {mutation.isError && (
            <div className="sm:col-span-6">
              <FormError error={mutation.error} />
              {duplicateEmail && (
                <p className="mt-2 text-sm text-muted-foreground">
                  {client
                    ? "Cada e-mail fica em um cadastro só. Use outro ou deixe em branco."
                    : "Se for a mesma pessoa, atualize o cadastro dela com o que você preencheu. Se não for, use outro e-mail ou deixe em branco."}
                </p>
              )}
              {duplicatePhone && (
                <p className="mt-2 text-sm text-muted-foreground">
                  Se for outra pessoa que usa o mesmo número, salve mesmo assim.
                </p>
              )}
            </div>
          )}
          <DialogFooter className="sm:col-span-6">
            <Button type="button" variant="outline" onClick={onClose}>
              Cancelar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              {duplicatePhone
                ? "Salvar mesmo assim"
                : confirmed.updateExisting
                  ? "Atualizar o cadastro"
                  : client ? "Salvar alterações" : "Cadastrar cliente"}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
