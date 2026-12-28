import type { Href } from "expo-router";
import { AccountMenu } from "@/components/account-menu";

const LINKS: { href: Href; label: string }[] = [
  { href: "/conta/dados", label: "Seus dados" },
  { href: "/conta/senha", label: "Trocar senha" },
  { href: "/conta/avisos", label: "Avisos" },
  { href: "/conta/termos", label: "Termos" },
  { href: "/conta/excluir", label: "Excluir conta" },
];

export default function ProfileScreen() {
  return <AccountMenu links={LINKS} />;
}
