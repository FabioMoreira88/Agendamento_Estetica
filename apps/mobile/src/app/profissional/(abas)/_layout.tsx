import { useSession } from "@/components/session-provider";
import { TabBar } from "@/components/tab-bar";
import { canInUnit, COMMISSIONS } from "@/lib/access";

export default function TabsLayout() {
  const { profile } = useSession();
  return (
    <TabBar
      tabs={[
        { name: "index", title: "Agenda", icon: "calendar" },
        { name: "clientes", title: "Clientes", icon: "people" },
        {
          name: "comissoes",
          title: "Comissões",
          icon: "cash",
          hidden: !profile?.commissionsEnabled || !canInUnit(profile, COMMISSIONS),
        },
        { name: "perfil", title: "Perfil", icon: "person" },
      ]}
    />
  );
}
