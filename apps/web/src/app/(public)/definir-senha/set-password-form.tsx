"use client";

import { setPassword } from "@agendamento-estetica/api-client";
import { useMutation } from "@tanstack/react-query";
import Link from "next/link";
import { useState, useSyncExternalStore } from "react";
import { FormError } from "@/components/form";
import { NewPasswordFields } from "@/components/new-password-fields";
import { Button } from "@/components/ui/button";

const noSubscription = () => () => {};

/** O segredo vem depois do # do endereço, parte que o navegador não envia ao servidor nem grava em logs. */
function useLinkToken(): string | undefined {
  return useSyncExternalStore(
    noSubscription,
    () => window.location.hash.slice(1),
    () => undefined,
  );
}

export function SetPasswordForm() {
  const token = useLinkToken();
  const [mismatch, setMismatch] = useState(false);
  const mutation = useMutation({
    mutationFn: (password: string) => setPassword({ body: { token: token ?? "", password }, throwOnError: true }),
  });

  if (token === undefined) return null;
  if (mutation.isSuccess) {
    return (
      <div role="status" className="flex flex-col gap-4">
        <h1 className="text-xl font-semibold">Senha definida</h1>
        <p className="text-sm text-muted-foreground">Agora você já pode entrar com o seu e-mail e a nova senha.</p>
        <Button asChild>
          <Link href="/entrar">Entrar</Link>
        </Button>
      </div>
    );
  }
  if (!token) {
    return (
      <div className="flex flex-col gap-2">
        <h1 className="text-xl font-semibold">Link incompleto</h1>
        <p className="text-sm text-muted-foreground">
          Abra o link inteiro que você recebeu. Se não funcionar, peça um novo a quem enviou.
        </p>
      </div>
    );
  }
  return (
    <form
      method="post"
      className="flex flex-col gap-4"
      onSubmit={(event) => {
        event.preventDefault();
        const form = new FormData(event.currentTarget);
        const matches = form.get("password") === form.get("confirmation");
        setMismatch(!matches);
        if (matches) mutation.mutate(String(form.get("password")));
      }}
    >
      <h1 className="text-xl font-semibold">Definir senha</h1>
      <FormError error={mutation.error} />
      <NewPasswordFields name="password" error={mutation.error} mismatch={mismatch} />
      <Button type="submit" disabled={mutation.isPending}>
        {mutation.isPending ? "Salvando…" : "Salvar senha"}
      </Button>
    </form>
  );
}
