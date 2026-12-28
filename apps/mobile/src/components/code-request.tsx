import { useMutation } from "@tanstack/react-query";
import { useState, type ReactNode } from "react";
import { fieldError } from "@/lib/problem";
import { Button } from "./button";
import { FormError, Notice } from "./feedback";
import { Field } from "./field";
import { Text } from "./text";

/** Primeiro o e-mail, depois o código que chegou nele com os outros campos. */
export function CodeRequest({
  intro,
  request,
  children,
}: {
  intro: string;
  request: (email: string) => Promise<unknown>;
  children: (email: string) => ReactNode;
}) {
  const [email, setEmail] = useState("");
  const [sent, setSent] = useState(false);
  const mutation = useMutation({ mutationFn: () => request(email.trim()), onSuccess: () => setSent(true) });

  if (!sent) {
    return (
      <>
        <Text>{intro}</Text>
        <FormError error={mutation.error} />
        <Field
          label="E-mail"
          value={email}
          onChangeText={setEmail}
          keyboardType="email-address"
          autoCapitalize="none"
          autoComplete="email"
          error={fieldError(mutation.error, "email")}
        />
        <Button disabled={!email.trim()} busy={mutation.isPending} onPress={() => mutation.mutate()}>
          Receber código
        </Button>
      </>
    );
  }
  return (
    <>
      <Notice>{`Enviamos uma mensagem para ${email.trim()}. Se não chegar em alguns minutos, veja a caixa de spam.`}</Notice>
      {children(email.trim())}
      <FormError error={mutation.error} />
      <Button variant="link" busy={mutation.isPending} onPress={() => mutation.mutate()}>
        Enviar outro código
      </Button>
      <Button
        variant="link"
        onPress={() => {
          mutation.reset();
          setSent(false);
        }}
      >
        Usar outro e-mail
      </Button>
    </>
  );
}

export function CodeField({ value, onChange, error }: { value: string; onChange: (code: string) => void; error: unknown }) {
  return (
    <Field
      label="Código"
      hint="Os 6 números que chegaram por e-mail."
      value={value}
      onChangeText={(text) => onChange(text.replace(/\D/g, ""))}
      keyboardType="number-pad"
      autoComplete="one-time-code"
      textContentType="oneTimeCode"
      maxLength={6}
      error={fieldError(error, "code")}
    />
  );
}
