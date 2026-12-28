"use client";

import { login } from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useRouter, useSearchParams } from "next/navigation";
import { FormError, text, TextField } from "@/components/form";
import { Button } from "@/components/ui/button";
import { safeReturnPath } from "@/lib/access";
import { startSession } from "@/lib/session";

export function LoginForm() {
  const router = useRouter();
  const params = useSearchParams();
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: async (form: FormData) => {
      const { data } = await login({
        body: { email: text(form, "email"), password: String(form.get("password")), client: "WEB" },
        throwOnError: true,
      });
      return data;
    },
    onSuccess: (tokens) => {
      queryClient.clear();
      startSession(tokens.accessToken);
      router.replace(safeReturnPath(params.get("voltar")));
    },
  });

  return (
    <form
      method="post"
      className="flex flex-col gap-4"
      onSubmit={(event) => {
        event.preventDefault();
        mutation.mutate(new FormData(event.currentTarget));
      }}
    >
      <h1 className="text-xl font-semibold">Entrar</h1>
      <FormError error={mutation.error} />
      <TextField label="E-mail" name="email" type="email" autoComplete="username" required autoFocus />
      <TextField label="Senha" name="password" type="password" autoComplete="current-password" required />
      <Button type="submit" disabled={mutation.isPending || mutation.isSuccess}>
        {mutation.isPending ? "Entrando…" : "Entrar"}
      </Button>
      <p className="text-sm text-muted-foreground">
        Esqueceu a senha? Peça um novo link de acesso a um administrador ou ao gerente da sua unidade.
      </p>
    </form>
  );
}
