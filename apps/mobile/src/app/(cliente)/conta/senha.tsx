import { changePassword } from "@agendamento-estetica/api-client";
import { useMutation } from "@tanstack/react-query";
import { useState } from "react";
import { Button } from "@/components/button";
import { FormError, Notice } from "@/components/feedback";
import { NEW_PASSWORD_HINT, PasswordField } from "@/components/password-field";
import { Screen } from "@/components/screen";
import { fieldError } from "@/lib/problem";

export default function PasswordScreen() {
  const [currentPassword, setCurrentPassword] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const mutation = useMutation({
    mutationFn: () => changePassword({ body: { currentPassword, newPassword }, throwOnError: true }),
    onSuccess: () => {
      setCurrentPassword("");
      setNewPassword("");
    },
  });

  return (
    <Screen>
      <FormError error={mutation.error} />
      {mutation.isSuccess && <Notice>Senha alterada. Os outros aparelhos foram desconectados.</Notice>}
      <PasswordField
        label="Senha atual"
        value={currentPassword}
        onChangeText={setCurrentPassword}
        autoComplete="current-password"
        error={fieldError(mutation.error, "currentPassword")}
      />
      <PasswordField
        label="Nova senha"
        hint={NEW_PASSWORD_HINT}
        value={newPassword}
        onChangeText={setNewPassword}
        autoComplete="new-password"
        error={fieldError(mutation.error, "newPassword")}
      />
      <Button
        disabled={!currentPassword || !newPassword}
        busy={mutation.isPending}
        onPress={() => mutation.mutate()}
      >
        Trocar senha
      </Button>
    </Screen>
  );
}
