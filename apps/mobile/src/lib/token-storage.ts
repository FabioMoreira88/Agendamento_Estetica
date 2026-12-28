import * as SecureStore from "expo-secure-store";

const KEY = "refresh-token";

/** Chaveiro do iOS e Keystore do Android. Só o token de renovação fica no aparelho. */
export const tokenStorage = {
  read: () => SecureStore.getItemAsync(KEY),
  save: (token: string) =>
    SecureStore.setItemAsync(KEY, token, { keychainAccessible: SecureStore.AFTER_FIRST_UNLOCK }),
  clear: () => SecureStore.deleteItemAsync(KEY),
};
