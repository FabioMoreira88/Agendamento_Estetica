import { registerMyDevice, removeMyDevice } from "@agendamento-estetica/api-client";
import Constants from "expo-constants";
import { isRunningInExpoGo } from "expo";
import type * as NotificationsModule from "expo-notifications";
import { Platform } from "react-native";
import type { PushState } from "./push-state";

const projectId: string | undefined = Constants.expoConfig?.extra?.eas?.projectId;

/** O mesmo nome que o servidor usa. Sem o canal, o Android não mostra o aviso. */
const CHANNEL = "avisos";

/** Nulo quando este aplicativo não recebe avisos. O Expo Go não os recebe, e só carregar a biblioteca nele já reclama. */
export const Notifications: typeof NotificationsModule | null =
  // eslint-disable-next-line @typescript-eslint/no-require-imports
  projectId && !isRunningInExpoGo() ? require("expo-notifications") : null;

// Com o aplicativo aberto, o aviso também aparece.
Notifications?.setNotificationHandler({
  handleNotification: async () => ({
    shouldShowBanner: true,
    shouldShowList: true,
    shouldPlaySound: true,
    shouldSetBadge: false,
  }),
});

/** Lê a permissão do celular e deixa o servidor de acordo com ela, porque a pessoa pode mudá-la nos ajustes. */
export async function syncPush(): Promise<PushState> {
  if (!Notifications) return "unavailable";
  const permission = await Notifications.getPermissionsAsync();
  const granted = permission.ios
    ? permission.ios.status >= Notifications.IosAuthorizationStatus.AUTHORIZED
    : permission.status === "granted";
  if (!granted) {
    await removeMyDevice({ throwOnError: true });
    if (permission.status === "undetermined") return "new";
    return permission.canAskAgain ? "refused" : "blocked";
  }
  await createChannel();
  const { data: token } = await Notifications.getExpoPushTokenAsync({ projectId });
  await registerMyDevice({ body: { token }, throwOnError: true });
  return "on";
}

export async function askForPush() {
  if (!Notifications) return;
  // O Android só mostra o pedido depois que existe um canal.
  await createChannel();
  await Notifications.requestPermissionsAsync();
}

/** Vale também sem internet, quando o servidor não fica sabendo da saída. */
export function forgetDevice() {
  Notifications?.unregisterForNotificationsAsync().catch(() => undefined);
}

async function createChannel() {
  if (Platform.OS !== "android") return;
  await Notifications?.setNotificationChannelAsync(CHANNEL, {
    name: "Avisos dos seus horários",
    importance: Notifications.AndroidImportance.HIGH,
  });
}
