import {
  Boxes,
  ArrowLeftRight,
  Banknote,
  Building2,
  CalendarDays,
  CalendarOff,
  ChartColumn,
  ContactRound,
  CreditCard,
  DoorOpen,
  FileCheck,
  FileText,
  History,
  HandCoins,
  Hourglass,
  House,
  KeyRound,
  Layers,
  ReceiptText,
  Sparkles,
  UserRound,
  Users,
  type LucideIcon,
} from "lucide-react";
import { COMMISSIONS, type PermissionCode } from "@/lib/access";

export type NavigationItem = {
  href: string;
  label: string;
  description: string;
  icon: LucideIcon;
  /** Com uma lista, basta uma das permissões. */
  permission?: PermissionCode | PermissionCode[];
};

/** Só módulos que já funcionam entram aqui. */
export const NAVIGATION: NavigationItem[] = [
  { href: "/", label: "Início", description: "", icon: House },
  {
    href: "/agenda",
    label: "Agenda",
    description: "Veja os atendimentos do dia e marque novos",
    icon: CalendarDays,
    permission: ["appointment:read", "appointment:own"],
  },
  {
    href: "/espera",
    label: "Lista de espera",
    description: "Anote quem quer ser chamado se abrir uma vaga",
    icon: Hourglass,
    permission: "appointment:manage",
  },
  {
    href: "/contas",
    label: "Contas e pagamentos",
    description: "Receba pelos atendimentos e pacotes e veja quem ainda deve",
    icon: ReceiptText,
    permission: "sale:read",
  },
  {
    href: "/pacotes",
    label: "Pacotes",
    description: "Venda pacotes de sessões e veja quantas cada cliente ainda tem",
    icon: Layers,
    permission: "package:sell",
  },
  {
    href: "/caixa",
    label: "Caixa",
    description: "Abra e feche o caixa e registre sangrias e suprimentos",
    icon: Banknote,
    permission: "cash:operate",
  },
  {
    href: "/cartao",
    label: "Recebimentos do cartão",
    description: "Veja o que a operadora vai depositar e confira com o extrato",
    icon: CreditCard,
    permission: "card:manage",
  },
  {
    href: "/comissoes",
    label: "Comissões",
    description: "Veja o que cada profissional tem a receber",
    icon: HandCoins,
    permission: COMMISSIONS,
  },
  {
    href: "/despesas",
    label: "Contas a pagar",
    description: "Registre as despesas e veja o que vence primeiro",
    icon: FileText,
    permission: "payable:manage",
  },
  {
    href: "/fluxo-de-caixa",
    label: "Fluxo de caixa",
    description: "Veja o que entrou, o que saiu e o que está previsto",
    icon: ArrowLeftRight,
    permission: "cash-flow:manage",
  },
  {
    href: "/indicadores",
    label: "Indicadores",
    description: "Acompanhe faturamento, margem e lucro de cada mês",
    icon: ChartColumn,
    permission: "cash-flow:manage",
  },
  {
    href: "/estoque",
    label: "Estoque",
    description: "Registre o que entra e sai e veja o que está acabando",
    icon: Boxes,
    permission: "stock:manage",
  },
  {
    href: "/clientes",
    label: "Clientes",
    description: "Cadastre clientes e registre consentimentos",
    icon: ContactRound,
    permission: "client:read",
  },
  {
    href: "/profissionais",
    label: "Profissionais",
    description: "Defina quem faz cada serviço e em quais horários",
    icon: UserRound,
    permission: "professional:read",
  },
  {
    href: "/bloqueios",
    label: "Folgas e bloqueios",
    description: "Feche a agenda em folgas, férias e feriados",
    icon: CalendarOff,
    permission: "professional:read",
  },
  {
    href: "/servicos",
    label: "Serviços",
    description: "Consulte durações, preços e o que cada serviço exige",
    icon: Sparkles,
    permission: "catalog:read",
  },
  {
    href: "/salas",
    label: "Salas e equipamentos",
    description: "Veja o que cada unidade tem para os atendimentos",
    icon: DoorOpen,
    permission: "catalog:read",
  },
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
    href: "/termos",
    label: "Termos de consentimento",
    description: "Publique os textos que os clientes aceitam",
    icon: FileCheck,
    permission: "consent-term:manage",
  },
  {
    href: "/auditoria",
    label: "Auditoria",
    description: "Veja quem alterou o quê e quando",
    icon: History,
    permission: "audit:read",
  },
];
