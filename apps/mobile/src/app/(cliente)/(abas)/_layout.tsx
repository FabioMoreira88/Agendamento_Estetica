import { TabBar, type Tab } from "@/components/tab-bar";

const TABS: Tab[] = [
  { name: "index", title: "Início", icon: "calendar-outline" },
  { name: "pacotes", title: "Pacotes", icon: "gift-outline" },
  { name: "pagamentos", title: "Pagamentos", icon: "receipt-outline" },
  { name: "perfil", title: "Perfil", icon: "person-outline" },
];

export default function TabsLayout() {
  return <TabBar tabs={TABS} />;
}
