import type { PushState } from "./push-state";

/** O navegador serve só para os testes automáticos e não recebe avisos. */
export const Notifications = null;
export const syncPush = async (): Promise<PushState> => "unavailable";
export const askForPush = async () => undefined;
export const forgetDevice = () => undefined;
