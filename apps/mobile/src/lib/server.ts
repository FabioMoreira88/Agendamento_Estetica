import Constants from "expo-constants";
import { Platform } from "react-native";

/** Porta em que o Docker publica o sistema completo neste computador. */
const LOCAL_PORT = 8000;

/** No desenvolvimento, sem endereço definido, usa o computador que abriu o aplicativo. */
function findServer(): string {
  const configured = process.env.EXPO_PUBLIC_API_URL;
  if (configured) return configured.replace(/\/$/, "");
  if (Platform.OS === "web") return "";
  const host = Constants.expoConfig?.hostUri?.split(":")[0];
  if (__DEV__ && host) return `http://${host}:${LOCAL_PORT}`;
  throw new Error("Defina EXPO_PUBLIC_API_URL com o endereço do sistema.");
}

export const SERVER = findServer();
