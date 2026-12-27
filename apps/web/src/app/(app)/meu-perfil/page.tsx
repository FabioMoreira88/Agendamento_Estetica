"use client";

import { changePassword, updateProfile } from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useRef, useState } from "react";
import { toast } from "sonner";
import { FormError, text, TextField } from "@/components/form";
import { NewPasswordFields } from "@/components/new-password-fields";
import { PageHeader } from "@/components/page";
import { PROFILE_KEY, useSession } from "@/components/session-provider";
import { Button } from "@/components/ui/button";

export default function ProfilePage() {
  return (
    <>
      <PageHeader title="Meu perfil" />
      <div className="grid items-start gap-6 lg:grid-cols-2">
        <DetailsForm />
        <PasswordForm />
      </div>
    </>
  );
}

function DetailsForm() {
  const { profile } = useSession();
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: async (form: FormData) => {
      const { data } = await updateProfile({
        body: { version: profile.version, name: text(form, "name"), phone: text(form, "phone") },
        throwOnError: true,
      });
      return data;
    },
    onSuccess: (updated) => {
      queryClient.setQueryData(PROFILE_KEY, updated);
      toast.success("Dados salvos");
    },
    onError: () => queryClient.invalidateQueries({ queryKey: PROFILE_KEY }),
  });

  return (
    <form
      method="post"
      className="flex flex-col gap-4 rounded-lg border bg-card p-6"
      onSubmit={(event) => {
        event.preventDefault();
        mutation.mutate(new FormData(event.currentTarget));
      }}
    >
      <h2 className="font-semibold">Seus dados</h2>
      <FormError error={mutation.error} />
      <TextField
        label="Nome"
        name="name"
        defaultValue={profile.name}
        autoComplete="name"
        maxLength={120}
        required
        error={mutation.error}
      />
      <TextField
        label="Telefone"
        name="phone"
        type="tel"
        defaultValue={profile.phone}
        autoComplete="tel"
        maxLength={20}
        error={mutation.error}
      />
      <TextField
        label="E-mail"
        name="email"
        value={profile.email}
        readOnly
        hint="Para trocar o e-mail, fale com um administrador."
      />
      <Button type="submit" className="self-start" disabled={mutation.isPending}>
        Salvar dados
      </Button>
    </form>
  );
}

function PasswordForm() {
  const formRef = useRef<HTMLFormElement>(null);
  const [mismatch, setMismatch] = useState(false);
  const mutation = useMutation({
    mutationFn: (form: FormData) =>
      changePassword({
        body: { currentPassword: String(form.get("currentPassword")), newPassword: String(form.get("newPassword")) },
        throwOnError: true,
      }),
    onSuccess: () => {
      formRef.current?.reset();
      toast.success("Senha alterada. As outras sessões foram encerradas.");
    },
  });

  return (
    <form
      ref={formRef}
      method="post"
      className="flex flex-col gap-4 rounded-lg border bg-card p-6"
      onSubmit={(event) => {
        event.preventDefault();
        const form = new FormData(event.currentTarget);
        const matches = form.get("newPassword") === form.get("confirmation");
        setMismatch(!matches);
        if (matches) mutation.mutate(form);
      }}
    >
      <h2 className="font-semibold">Trocar senha</h2>
      <FormError error={mutation.error} />
      <TextField
        label="Senha atual"
        name="currentPassword"
        type="password"
        autoComplete="current-password"
        required
        error={mutation.error}
      />
      <NewPasswordFields name="newPassword" error={mutation.error} mismatch={mismatch} />
      <Button type="submit" className="self-start" disabled={mutation.isPending}>
        Trocar senha
      </Button>
    </form>
  );
}
