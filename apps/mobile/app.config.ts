import type { ExpoConfig } from "expo/config";

const apiUrl = process.env.EXPO_PUBLIC_API_URL;
if (process.env.EAS_BUILD_PROFILE === "production" && !apiUrl?.startsWith("https://")) {
  throw new Error("Defina EXPO_PUBLIC_API_URL com o endereço https:// do sistema antes de gerar o aplicativo.");
}

const config: ExpoConfig = {
  name: process.env.APP_NAME ?? "Agendamento Estética",
  slug: "agendamento-estetica",
  scheme: "agendamentoestetica",
  version: "0.1.0",
  orientation: "portrait",
  userInterfaceStyle: "light",
  icon: "./assets/icon.png",
  ios: { bundleIdentifier: "br.com.agendamentoestetica.app", supportsTablet: true },
  android: {
    package: "br.com.agendamentoestetica.app",
    adaptiveIcon: { foregroundImage: "./assets/icon-foreground.png", backgroundColor: "#0268a5" },
    // Os avisos no Android passam pelo Firebase. Sem o arquivo dele, o aplicativo funciona, mas não recebe avisos.
    googleServicesFile: process.env.GOOGLE_SERVICES_JSON,
  },
  plugins: [
    "expo-router",
    // O aplicativo não usa biometria, então não pede a permissão.
    ["expo-secure-store", { faceIDPermission: false }],
    ["expo-splash-screen", { backgroundColor: "#0268a5", image: "./assets/icon-foreground.png", imageWidth: 220 }],
    ["expo-notifications", { icon: "./assets/icon-notification.png", color: "#0268a5", defaultChannel: "avisos" }],
  ],
  // A conta do Expo que entrega os avisos. Vazio, o aplicativo não oferece os avisos no celular.
  extra: { eas: { projectId: process.env.EAS_PROJECT_ID || undefined } },
  // A versão de navegador serve só para os testes automáticos.
  web: { output: "single", bundler: "metro" },
  experiments: { typedRoutes: true, reactCompiler: true },
};

export default config;
