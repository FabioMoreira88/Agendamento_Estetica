import { confirmPasswordReset, login, requestPasswordReset } from "@agendamento-estetica/api-client";
import { useMutation } from "@tanstack/react-query";
import { useState } from "react";
import { Button } from "@/components/button";
import { CodeField, CodeRequest } from "@/components/code-request";
import { FormError } from "@/components/feedback";
import { NEW_PASSWORD_HINT, PasswordField } from "@/components/password-field";
import { Screen } from "@/components/screen";
import { useSession } from "@/components/session-provider";
import { fieldError } from "@/lib/problem";

export default function PasswordResetScreen() {
  return (
    <Screen>
      <CodeRequest
        intro="Informe o e-mail da sua conta. Enviaremos um código para você criar outra senha."
        request={(email) => requestPasswordReset({ body: { email }, throwOnError: true })}
      >
        {(email) => <NewPasswordForm email={email} />}
      </CodeRequest>
    </Screen>
  );
}

function NewPasswordForm({ email }: { email: string }) {
  const { enter } = useSession();
  const [code, setCode] = useState("");
  const [password, setPassword] = useState("");
  const mutation = useMutation({
    mutationFn: async () => {
      await confirmPasswordReset({ body: { email, code, password }, throwOnError: true });
      await enter((await login({ body: { email, password, client: "MOBILE" }, throwOnError: true })).data);
    },
  });

  return (
    <>
      <FormError error={mutation.error} />
      <CodeField value={code} onChange={setCode} error={mutation.error} />
      <PasswordField
        label="Nova senha"
        hint={NEW_PASSWORD_HINT}
        value={password}
        onChangeText={setPassword}
        autoComplete="new-password"
        error={fieldError(mutation.error, "password")}
      />
      <Button disabled={code.length < 6 || !password} busy={mutation.isPending} onPress={() => mutation.mutate()}>
        Salvar e entrar
      </Button>
    </>
  );
}
