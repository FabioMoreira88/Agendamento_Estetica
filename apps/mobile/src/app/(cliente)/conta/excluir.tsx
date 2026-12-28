import { closeAccount } from "@agendamento-estetica/api-client";
import { useMutation } from "@tanstack/react-query";
import { useState } from "react";
import { Button } from "@/components/button";
import { FormError } from "@/components/feedback";
import { PasswordField } from "@/components/password-field";
import { Screen } from "@/components/screen";
import { useSession } from "@/components/session-provider";
import { Text } from "@/components/text";
import { fieldError } from "@/lib/problem";

export default function CloseAccountScreen() {
  const { leave } = useSession();
  const [password, setPassword] = useState("");
  const mutation = useMutation({
    mutationFn: async () => {
      await closeAccount({ body: { password }, throwOnError: true });
      await leave();
    },
  });

  return (
    <Screen>
      <Text>Sua conta deixa de existir e você não entra mais no aplicativo. Isso não pode ser desfeito.</Text>
      <Text>
        O estabelecimento guarda o histórico dos atendimentos e pagamentos pelo tempo que a lei exige. Se você tem
        horários marcados, cancele antes.
      </Text>
      <FormError error={mutation.error} />
      <PasswordField
        label="Sua senha"
        value={password}
        onChangeText={setPassword}
        autoComplete="current-password"
        error={fieldError(mutation.error, "password")}
      />
      <Button variant="danger" disabled={!password} busy={mutation.isPending} onPress={() => mutation.mutate()}>
        Excluir minha conta
      </Button>
    </Screen>
  );
}
