import { useSession } from "@/components/session-provider";
import { TabBar } from "@/components/tab-bar";
import { canInUnit, COMMISSIONS } from "@/lib/access";

export default function TabsLayout() {
  const { profile } = useSession();
  return (
    <TabBar
      tabs={[
        { name: "index", title: "Agenda", icon: "calendar-outline" },
        { name: "clientes", title: "Clientes", icon: "people-outline" },
        { name: "comissoes", title: "Comissões", icon: "cash-outline", hidden: !canInUnit(profile, COMMISSIONS) },
        { name: "perfil", title: "Perfil", icon: "person-outline" },
      ]}
    />
  );
}
