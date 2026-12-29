import { useSyncExternalStore } from "react";
import { DARK_CLASS, STORAGE_KEY } from "@/lib/theme-script";

export type Theme = "claro" | "escuro";

const listeners = new Set<() => void>();

function subscribe(listener: () => void) {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

const current = (): Theme => (document.documentElement.classList.contains(DARK_CLASS) ? "escuro" : "claro");

export function useTheme(): Theme {
  return useSyncExternalStore(subscribe, current, () => "claro");
}

/** A escolha fica neste navegador, e não na conta: a mesma pessoa pode preferir outro tema em outro computador. */
export function setTheme(theme: Theme) {
  document.documentElement.classList.toggle(DARK_CLASS, theme === "escuro");
  try {
    localStorage.setItem(STORAGE_KEY, theme);
  } catch {
    // Sem armazenamento, a escolha vale até recarregar a página.
  }
  listeners.forEach((listener) => listener());
}
