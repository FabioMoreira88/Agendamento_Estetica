import type { ClientPackage } from "@agendamento-estetica/api-client";
import { useQuery } from "@tanstack/react-query";
import { Badge, Card, Row } from "@/components/card";
import { Loaded } from "@/components/feedback";
import { Hero } from "@/components/hero";
import { Screen } from "@/components/screen";
import { Text } from "@/components/text";
import type { Tone } from "@/lib/booking";
import { formatMoney, formatPlainDate } from "@/lib/format";
import { packagesQuery } from "@/lib/own-data";

const STATUS: Record<ClientPackage["status"], { label: string; tone: Tone }> = {
  ACTIVE: { label: "Ativo", tone: "good" },
  FINISHED: { label: "Concluído", tone: "neutral" },
  EXPIRED: { label: "Vencido", tone: "bad" },
  CANCELLED: { label: "Cancelado", tone: "bad" },
};

export default function PackagesScreen() {
  const packages = useQuery(packagesQuery);
  return (
    <Screen top onRefresh={() => packages.refetch()} refreshing={packages.isRefetching}>
      <Hero art="team" title="Seus pacotes" subtitle="As sessões que você já comprou" />
      <Loaded query={packages}>
        {(list) =>
          list.length === 0 ? (
            <Text tone="muted">Você ainda não tem pacotes. Eles são vendidos na recepção.</Text>
          ) : (
            list.map((pack) => <PackageCard key={pack.id} pack={pack} />)
          )
        }
      </Loaded>
    </Screen>
  );
}

function PackageCard({ pack }: { pack: ClientPackage }) {
  const { label, tone } = STATUS[pack.status];
  return (
    <Card>
      <Badge tone={tone}>{label}</Badge>
      <Text variant="heading">{pack.name}</Text>
      {pack.items.map(({ serviceId, description, sessions, used }) => (
        <Row key={serviceId} label={description} value={`${used} de ${sessions} usadas`} />
      ))}
      <Text variant="small" tone="muted">
        Só em {pack.unit.name}, válido até {formatPlainDate(pack.expiresOn)}
      </Text>
      {pack.balance > 0 && <Row strong label="Falta pagar" value={formatMoney(pack.balance)} />}
    </Card>
  );
}
