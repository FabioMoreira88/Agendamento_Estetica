const KEY = "refresh-token";

/** O navegador serve só para os testes automáticos, sem um lugar seguro para o token. */
export const tokenStorage = {
  read: async () => sessionStorage.getItem(KEY),
  save: async (token: string) => sessionStorage.setItem(KEY, token),
  clear: async () => sessionStorage.removeItem(KEY),
};
