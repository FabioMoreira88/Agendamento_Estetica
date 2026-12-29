import { confirmSignup, requestSignup } from "@agendamento-estetica/api-client";
import { maskPhone } from "@agendamento-estetica/masks";
import { useMutation } from "@tanstack/react-query";
import { useState } from "react";
import { Button } from "@/components/button";
import { CodeField, CodeRequest } from "@/components/code-request";
import { FormError } from "@/components/feedback";
import { Field } from "@/components/field";
import { NEW_PASSWORD_HINT, PasswordField } from "@/components/password-field";
import { Screen } from "@/components/screen";
import { useSession } from "@/components/session-provider";
import { fieldError } from "@/lib/problem";

export default function SignupScreen() {
  return (
    <Screen>
      <CodeRequest
        intro="Informe seu e-mail. Enviaremos um código para confirmar que ele é seu."
        request={(email) => requestSignup({ body: { email }, throwOnError: true })}
      >
        {(email) => <SignupForm email={email} />}
      </CodeRequest>
    </Screen>
  );
}

function SignupForm({ email }: { email: string }) {
  const { enter } = useSession();
  const [code, setCode] = useState("");
  const [name, setName] = useState("");
  const [phone, setPhone] = useState("");
  const [password, setPassword] = useState("");
  const mutation = useMutation({
    mutationFn: async () => {
      const body = { email, code, name: name.trim(), phone: phone.trim(), password, client: "MOBILE" as const };
      await enter((await confirmSignup({ body, throwOnError: true })).data);
    },
  });

  return (
    <>
      <FormError error={mutation.error} />
      <CodeField value={code} onChange={setCode} error={mutation.error} />
      <Field
        label="Nome completo"
        value={name}
        onChangeText={setName}
        autoComplete="name"
        autoCapitalize="words"
        maxLength={120}
        error={fieldError(mutation.error, "name")}
      />
      <Field
        label="Celular com DDD"
        value={phone}
        onChangeText={(text) => setPhone(maskPhone(text))}
        keyboardType="phone-pad"
        autoComplete="tel"
        maxLength={20}
        error={fieldError(mutation.error, "phone")}
      />
      <PasswordField
        label="Crie uma senha"
        hint={NEW_PASSWORD_HINT}
        value={password}
        onChangeText={setPassword}
        autoComplete="new-password"
        error={fieldError(mutation.error, "password")}
      />
      <Button
        disabled={code.length < 6 || !name.trim() || !phone.trim() || !password}
        busy={mutation.isPending}
        onPress={() => mutation.mutate()}
      >
        Criar conta
      </Button>
    </>
  );
}
