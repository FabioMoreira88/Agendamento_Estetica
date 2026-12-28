import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useRouter } from "expo-router";
import { useEffect } from "react";
import { Notifications } from "@/lib/push";
import { pushQuery } from "@/lib/push-query";
import { screenOf } from "@/lib/push-state";

/** Mantém o celular registrado e abre a tela de que cada aviso trata. */
export function PushWatcher() {
  return Notifications && <Watcher notifications={Notifications} />;
}

function Watcher({ notifications }: { notifications: NonNullable<typeof Notifications> }) {
  const router = useRouter();
  const queryClient = useQueryClient();
  const tapped = notifications.useLastNotificationResponse();
  // Relê ao voltar para o aplicativo, porque a pessoa pode ter mudado a permissão nos ajustes.
  useQuery(pushQuery);

  useEffect(() => {
    const arrived = notifications.addNotificationReceivedListener(() => queryClient.invalidateQueries());
    // Registrar também dispara este evento, então só um endereço diferente pede outro registro.
    let known: unknown;
    const renewed = notifications.addPushTokenListener(({ data }) => {
      if (known !== undefined && known !== data) queryClient.invalidateQueries(pushQuery);
      known = data;
    });
    return () => {
      arrived.remove();
      renewed.remove();
    };
  }, [notifications, queryClient]);

  useEffect(() => {
    if (!tapped) return;
    notifications.clearLastNotificationResponse();
    queryClient.invalidateQueries();
    router.navigate(screenOf(tapped.notification.request.content.data));
  }, [notifications, queryClient, router, tapped]);

  return null;
}
