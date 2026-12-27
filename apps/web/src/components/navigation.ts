import { Building2, History, House, KeyRound, Users, type LucideIcon } from "lucide-react";
import type { PermissionCode } from "@/lib/access";

export type NavigationItem = {
  href: string;
  label: string;
  description: string;
  icon: LucideIcon;
  permission?: PermissionCode;
};

/** Só módulos que já funcionam entram aqui. */
export const NAVIGATION: NavigationItem[] = [
  { href: "/", label: "Início", description: "", icon: House },
  {
    href: "/usuarios",
    label: "Usuários",
    description: "Convide pessoas e defina onde cada uma atua",
    icon: Users,
    permission: "user:read",
  },
  {
    href: "/perfis",
    label: "Perfis e permissões",
    description: "Escolha o que cada perfil pode fazer",
    icon: KeyRound,
    permission: "role:manage",
  },
  {
    href: "/unidades",
    label: "Unidades",
    description: "Cadastre os endereços do estabelecimento",
    icon: Building2,
    permission: "unit:manage",
  },
  {
    href: "/auditoria",
    label: "Auditoria",
    description: "Veja quem alterou o quê e quando",
    icon: History,
    permission: "audit:read",
  },
];
