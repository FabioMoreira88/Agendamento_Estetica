import { keepPreviousData, useInfiniteQuery } from "@tanstack/react-query";
import { useRouter } from "expo-router";
import { useDeferredValue, useState } from "react";
import { Card } from "@/components/card";
import { Loaded } from "@/components/feedback";
import { Field } from "@/components/field";
import { More } from "@/components/more";
import { Hero } from "@/components/hero";
import { Screen } from "@/components/screen";
import { Text } from "@/components/text";
import { myClientsQuery } from "@/lib/work";

export default function ClientsScreen() {
  const router = useRouter();
  const [search, setSearch] = useState("");
  const name = useDeferredValue(search.trim());
  const clients = useInfiniteQuery({ ...myClientsQuery(name), placeholderData: keepPreviousData });
  return (
    <Screen top onRefresh={() => clients.refetch()} refreshing={clients.isRefetching && !clients.isPlaceholderData}>
      <Hero art="team" title="Seus clientes" subtitle="Quem você já atendeu ou vai atender" />
      <Field label="Procurar pelo nome" value={search} onChangeText={setSearch} autoCorrect={false} />
      <Loaded query={clients}>
        {({ pages }) => {
          const list = pages.flatMap(({ items }) => items);
          return list.length === 0 ? (
            <Text tone="muted">
              {name ? "Nenhum cliente seu com este nome." : "Quem você atender aparece aqui."}
            </Text>
          ) : (
            list.map((client) => (
              <Card
                key={client.id}
                label={client.name}
                onPress={() =>
                  router.push({
                    pathname: "/profissional/cliente/[id]",
                    params: { id: client.id, nome: client.name },
                  })
                }
              >
                <Text variant="strong">{client.name}</Text>
              </Card>
            ))
          );
        }}
      </Loaded>
      <More query={clients} />
    </Screen>
  );
}
