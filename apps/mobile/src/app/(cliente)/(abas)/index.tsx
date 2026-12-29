import { useQuery } from "@tanstack/react-query";
import { useRouter } from "expo-router";
import { AppointmentCard } from "@/components/appointment-card";
import { Button } from "@/components/button";
import { Card } from "@/components/card";
import { Loaded } from "@/components/feedback";
import { PushInvite } from "@/components/push-setting";
import { Hero } from "@/components/hero";
import { Screen } from "@/components/screen";
import { useSession } from "@/components/session-provider";
import { Text } from "@/components/text";
import { consentsQuery, upcomingQuery } from "@/lib/own-data";

export default function HomeScreen() {
  const router = useRouter();
  const { profile } = useSession();
  const upcoming = useQuery(upcomingQuery);
  const consents = useQuery(consentsQuery);
  const pendingTerm = consents.data?.some(
    ({ term, consentId, outdated }) => term.type === "DATA_USE" && (!consentId || outdated),
  );

  return (
    <Screen
      top
      onRefresh={() => upcoming.refetch()}
      refreshing={upcoming.isRefetching}
      footer={<Button onPress={() => router.push("/agendar")}>Agendar horário</Button>}
    >
      <Hero
        art="care"
        title={`Olá, ${profile?.name.split(" ")[0]}`}
        subtitle="Que bom ter você aqui. Escolha um serviço e o melhor horário."
      />
      {pendingTerm && (
        <Card onPress={() => router.push("/conta/termos")}>
          <Text variant="strong">Leia o termo de uso dos seus dados</Text>
          <Text variant="small" tone="muted">
            Ele explica como o estabelecimento cuida das suas informações.
          </Text>
        </Card>
      )}
      <PushInvite />
      <Text variant="heading">Próximos horários</Text>
      <Loaded query={upcoming}>
        {(appointments) =>
          appointments.length === 0 ? (
            <Text tone="muted">Você não tem horários marcados.</Text>
          ) : (
            appointments.map((appointment) => <AppointmentCard key={appointment.id} appointment={appointment} />)
          )
        }
      </Loaded>
      <Button variant="link" onPress={() => router.push("/historico")}>
        Ver histórico
      </Button>
    </Screen>
  );
}
