import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Linking, View } from "react-native";
import { Button } from "./button";
import { Card } from "./card";
import { FormError } from "./feedback";
import { Text } from "./text";
import { askForPush } from "@/lib/push";
import { pushQuery } from "@/lib/push-query";
import type { PushState } from "@/lib/push-state";

const HINTS: Record<Exclude<PushState, "unavailable">, string> = {
  on: "Ativados. Para desligar, use os ajustes do celular.",
  new: "Ative para saber na hora quando seu horário for confirmado ou mudar.",
  refused: "Ative para saber na hora quando seu horário for confirmado ou mudar.",
  blocked: "Desligados nos ajustes do celular. Ligue as notificações deste aplicativo para receber.",
};

function useActivation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: askForPush,
    onSettled: () => queryClient.invalidateQueries(pushQuery),
  });
}

/** Na tela inicial, só para quem ainda não respondeu. */
export function PushInvite() {
  const { data: state } = useQuery(pushQuery);
  const activation = useActivation();
  if (state !== "new") return null;
  return (
    <Card>
      <Text variant="strong">Receba os avisos neste celular</Text>
      <Text variant="small" tone="muted">
        {HINTS.new}
      </Text>
      <Button variant="outline" busy={activation.isPending} onPress={() => activation.mutate()}>
        Ativar avisos
      </Button>
    </Card>
  );
}

export function PushSetting() {
  const push = useQuery(pushQuery);
  const activation = useActivation();
  if (push.data === "unavailable" || (!push.data && !push.error)) return null;
  return (
    <View style={{ gap: 8 }}>
      <Text variant="strong">Receber neste celular</Text>
      {push.data && (
        <Text variant="small" tone="muted">
          {HINTS[push.data]}
        </Text>
      )}
      <FormError error={activation.error ?? push.error} />
      {push.error ? (
        <Button variant="outline" busy={push.isFetching} onPress={() => push.refetch()}>
          Tentar de novo
        </Button>
      ) : push.data === "blocked" ? (
        <Button variant="outline" onPress={() => Linking.openSettings()}>
          Abrir os ajustes
        </Button>
      ) : (
        push.data !== "on" && (
          <Button variant="outline" busy={activation.isPending} onPress={() => activation.mutate()}>
            Ativar avisos
          </Button>
        )
      )}
    </View>
  );
}
