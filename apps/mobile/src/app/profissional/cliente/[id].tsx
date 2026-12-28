import { useInfiniteQuery } from "@tanstack/react-query";
import { useLocalSearchParams, useRouter } from "expo-router";
import { Button } from "@/components/button";
import { Badge, Card } from "@/components/card";
import { Loaded } from "@/components/feedback";
import { More } from "@/components/more";
import { Screen } from "@/components/screen";
import { Text } from "@/components/text";
import { useProfessional } from "@/components/use-professional";
import { canInUnit, HEALTH_RECORD } from "@/lib/access";
import { capitalize, formatMoment } from "@/lib/format";
import { STATUS, visitsQuery } from "@/lib/work";

export default function ClientScreen() {
  const router = useRouter();
  const { id, nome } = useLocalSearchParams<{ id: string; nome?: string }>();
  const { profile, id: professionalId } = useProfessional();
  const visits = useInfiniteQuery(visitsQuery(professionalId, id));
  return (
    <Screen onRefresh={() => visits.refetch()} refreshing={visits.isRefetching}>
      <Text variant="title">{nome}</Text>
      {canInUnit(profile, HEALTH_RECORD) && (
        <Button
          variant="outline"
          onPress={() => router.push({ pathname: "/profissional/ficha/[id]", params: { id } })}
        >
          Ficha de saúde
        </Button>
      )}
      <Text variant="heading">Atendimentos com você</Text>
      <Loaded query={visits}>
        {({ pages }) =>
          pages
            .flatMap(({ items }) => items)
            .map((appointment) => {
              const { label, tone } = STATUS[appointment.status];
              const services = appointment.items
                .filter(({ professional }) => professional.id === professionalId)
                .map(({ service }) => service.name)
                .join(", ");
              const moment = capitalize(formatMoment(appointment.startsAt));
              return (
                <Card
                  key={appointment.id}
                  label={`${services}, ${moment}, ${label}`}
                  onPress={() =>
                    router.push({ pathname: "/profissional/atendimento/[id]", params: { id: appointment.id } })
                  }
                >
                  <Badge tone={tone}>{label}</Badge>
                  <Text variant="strong">{services}</Text>
                  <Text tone="muted">{moment}</Text>
                </Card>
              );
            })
        }
      </Loaded>
      <More query={visits} />
    </Screen>
  );
}
