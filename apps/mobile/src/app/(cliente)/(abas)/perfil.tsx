import { AccountMenu, type AccountLink } from "@/components/account-menu";

const LINKS: AccountLink[] = [
  { href: "/conta/dados", label: "Seus dados", icon: "person-outline" },
  { href: "/conta/senha", label: "Trocar senha", icon: "lock-closed-outline" },
  { href: "/conta/avisos", label: "Avisos", icon: "notifications-outline" },
  { href: "/conta/termos", label: "Termos", icon: "document-text-outline" },
  { href: "/conta/excluir", label: "Excluir conta", icon: "trash-outline" },
];

export default function ProfileScreen() {
  return <AccountMenu links={LINKS} />;
}
