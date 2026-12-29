import { AccountMenu } from "@/components/account-menu";

export default function ProfileScreen() {
  return (
    <AccountMenu
      links={[
        { href: "/profissional/conta/dados", label: "Seus dados", icon: "person-outline" },
        { href: "/profissional/conta/senha", label: "Trocar senha", icon: "lock-closed-outline" },
      ]}
    />
  );
}
