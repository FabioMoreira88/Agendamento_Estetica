import { Button } from "@/components/button";
import { Screen } from "@/components/screen";
import { useSession } from "@/components/session-provider";
import { Text } from "@/components/text";

/** Quem é da equipe e não é cliente usa o sistema web até a área do profissional chegar ao aplicativo. */
export default function StaffScreen() {
  const { profile, leave } = useSession();
  return (
    <Screen top>
      <Text variant="title">Olá, {profile?.name.split(" ")[0]}</Text>
      <Text>Por enquanto, o aplicativo atende só os clientes. Para o seu trabalho, use o sistema no navegador.</Text>
      <Button variant="outline" onPress={leave}>
        Sair
      </Button>
    </Screen>
  );
}
