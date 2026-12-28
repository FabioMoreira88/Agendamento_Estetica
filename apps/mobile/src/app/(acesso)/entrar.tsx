import { login } from "@agendamento-estetica/api-client";
import { useMutation } from "@tanstack/react-query";
import Constants from "expo-constants";
import { useRouter } from "expo-router";
import { useState } from "react";
import { View } from "react-native";
import { Button } from "@/components/button";
import { FormError } from "@/components/feedback";
import { Field } from "@/components/field";
import { PasswordField } from "@/components/password-field";
import { Screen } from "@/components/screen";
import { useSession } from "@/components/session-provider";
import { Text } from "@/components/text";

export default function LoginScreen() {
  const router = useRouter();
  const { enter } = useSession();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const mutation = useMutation({
    mutationFn: async () => {
      const { data } = await login({ body: { email: email.trim(), password, client: "MOBILE" }, throwOnError: true });
      await enter(data);
    },
  });

  return (
    <Screen top>
      <View style={{ gap: 6, marginTop: 24 }}>
        <Text variant="title">{Constants.expoConfig?.name}</Text>
        <Text tone="muted">Entre para agendar e acompanhar seus horários.</Text>
      </View>
      <FormError error={mutation.error} />
      <Field
        label="E-mail"
        value={email}
        onChangeText={setEmail}
        keyboardType="email-address"
        autoCapitalize="none"
        autoComplete="email"
        textContentType="username"
      />
      <PasswordField
        label="Senha"
        value={password}
        onChangeText={setPassword}
        autoComplete="current-password"
        textContentType="password"
        returnKeyType="go"
        onSubmitEditing={() => email && password && mutation.mutate()}
      />
      <Button disabled={!email || !password} busy={mutation.isPending} onPress={() => mutation.mutate()}>
        Entrar
      </Button>
      <Button variant="outline" onPress={() => router.push("/criar-conta")}>
        Criar conta
      </Button>
      <Button variant="link" onPress={() => router.push("/recuperar-senha")}>
        Esqueci a senha
      </Button>
    </Screen>
  );
}
