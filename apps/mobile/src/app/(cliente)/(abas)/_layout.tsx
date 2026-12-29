import { TabBar, type Tab } from "@/components/tab-bar";

const TABS: Tab[] = [
  { name: "index", title: "Início", icon: "calendar" },
  { name: "pacotes", title: "Pacotes", icon: "gift" },
  { name: "pagamentos", title: "Pagamentos", icon: "receipt" },
  { name: "perfil", title: "Perfil", icon: "person" },
];

export default function TabsLayout() {
  return <TabBar tabs={TABS} />;
}
