import { useState, type ComponentProps } from "react";
import { View } from "react-native";
import { Button } from "./button";
import { Field } from "./field";

export const NEW_PASSWORD_HINT = "Pelo menos 10 caracteres. Uma frase curta funciona bem.";

/** Mostrar a senha evita pedir que a pessoa digite duas vezes no teclado do celular. */
export function PasswordField(props: Omit<ComponentProps<typeof Field>, "secureTextEntry">) {
  const [visible, setVisible] = useState(false);
  return (
    <View>
      <Field autoCapitalize="none" autoCorrect={false} maxLength={128} {...props} secureTextEntry={!visible} />
      <View style={{ alignSelf: "flex-start" }}>
        <Button variant="link" onPress={() => setVisible(!visible)}>
          {visible ? "Esconder senha" : "Mostrar senha"}
        </Button>
      </View>
    </View>
  );
}
