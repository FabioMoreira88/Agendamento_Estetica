import { Button } from "@/components/button";
import { Screen } from "@/components/screen";
import { useSession } from "@/components/session-provider";
import { Text } from "@/components/text";

/** O aplicativo é de quem atende e de quem é atendido. O restante da equipe trabalha no sistema web. */
export default function StaffScreen() {
  const { profile, leave } = useSession();
  return (
    <Screen top>
      <Text variant="title">Olá, {profile?.name.split(" ")[0]}</Text>
      <Text>
        O aplicativo é para clientes e profissionais. Para o seu trabalho, use o sistema no navegador. Se você atende
        clientes, peça a um administrador para ligar o seu usuário ao seu cadastro de profissional.
      </Text>
      <Button variant="outline" onPress={leave}>
        Sair
      </Button>
    </Screen>
  );
}
