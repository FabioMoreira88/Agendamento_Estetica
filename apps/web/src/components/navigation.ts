import {
  Boxes,
  ArrowLeftRight,
  Banknote,
  Bell,
  Building2,
  CalendarDays,
  CalendarHeart,
  CalendarOff,
  ChartColumn,
  ChartPie,
  ContactRound,
  CreditCard,
  DoorOpen,
  FileCheck,
  FileSpreadsheet,
  FileText,
  Gauge,
  History,
  HandCoins,
  Hourglass,
  ImageIcon,
  KeyRound,
  Layers,
  ReceiptText,
  Scissors,
  Settings,
  SlidersHorizontal,
  Sparkles,
  UserRound,
  Users,
  Wallet,
  type LucideIcon,
} from "lucide-react";
import type { Profile } from "@agendamento-estetica/api-client";
import type { Illustration } from "@agendamento-estetica/illustrations";
import { can, COMMISSIONS, type PermissionCode } from "@/lib/access";

export type NavigationItem = {
  href: string;
  label: string;
  description: string;
  icon: LucideIcon;
  /** Com uma lista, basta uma das permissões. */
  permission: PermissionCode | PermissionCode[];
  /** Some quando o estabelecimento não trabalha com comissão. */
  commissions?: boolean;
};

export type NavigationSection = {
  label: string;
  icon: LucideIcon;
  /** Cada divisão tem a sua cor e a sua ilustração, no menu e na página inicial. */
  tone: Illustration;
  items: NavigationItem[];
};

/** Só módulos que já funcionam entram aqui. */
export const NAVIGATION: NavigationSection[] = [
  {
    label: "Atendimento",
    icon: CalendarHeart,
    tone: "care",
    items: [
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
        href: "/clientes",
        label: "Clientes",
        description: "Cadastre clientes e registre consentimentos",
        icon: ContactRound,
        permission: "client:read",
      },
      {
        href: "/pacotes",
        label: "Pacotes",
        description: "Venda pacotes de sessões e veja quantas cada cliente ainda tem",
        icon: Layers,
        permission: "package:sell",
      },
      {
        href: "/avisos",
        label: "Avisos",
        description: "Veja o que foi avisado aos clientes e o que não saiu",
        icon: Bell,
        permission: "notification:read",
      },
    ],
  },
  {
    label: "Financeiro",
    icon: Wallet,
    tone: "money",
    items: [
      {
        href: "/contas",
        label: "Contas e pagamentos",
        description: "Receba pelos atendimentos e pacotes e veja quem ainda deve",
        icon: ReceiptText,
        permission: "sale:read",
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
        href: "/despesas",
        label: "Contas a pagar",
        description: "Registre as despesas e veja o que vence primeiro",
        icon: FileText,
        permission: "payable:manage",
      },
      {
        href: "/comissoes",
        label: "Comissões",
        description: "Veja o que cada profissional tem a receber",
        icon: HandCoins,
        permission: COMMISSIONS,
        commissions: true,
      },
      {
        href: "/fluxo-de-caixa",
        label: "Fluxo de caixa",
        description: "Veja o que entrou, o que saiu e o que está previsto",
        icon: ArrowLeftRight,
        permission: "cash-flow:manage",
      },
    ],
  },
  {
    label: "Resultados",
    icon: ChartPie,
    tone: "results",
    items: [
      {
        href: "/painel",
        label: "Painel",
        description: "Acompanhe faturamento, agenda, contas e metas em um lugar só",
        icon: Gauge,
        permission: "report:read",
      },
      {
        href: "/indicadores",
        label: "Indicadores",
        description: "Acompanhe faturamento, margem e lucro de cada mês",
        icon: ChartColumn,
        permission: "cash-flow:manage",
      },
      {
        href: "/relatorios",
        label: "Relatórios",
        description: "Consulte o período que quiser e baixe em Excel ou PDF",
        icon: FileSpreadsheet,
        permission: "report:read",
      },
    ],
  },
  {
    label: "Serviços e equipe",
    icon: Scissors,
    tone: "team",
    items: [
      {
        href: "/servicos",
        label: "Serviços",
        description: "Consulte durações, preços e o que cada serviço exige",
        icon: Sparkles,
        permission: "catalog:read",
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
        href: "/salas",
        label: "Salas e equipamentos",
        description: "Veja o que cada unidade tem para os atendimentos",
        icon: DoorOpen,
        permission: "catalog:read",
      },
      {
        href: "/estoque",
        label: "Estoque",
        description: "Registre o que entra e sai e veja o que está acabando",
        icon: Boxes,
        permission: "stock:manage",
      },
    ],
  },
  {
    label: "Administração",
    icon: Settings,
    tone: "admin",
    items: [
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
        href: "/imagens",
        label: "Imagens",
        description: "Escolha a imagem que aparece no topo e no fundo das páginas",
        icon: ImageIcon,
        permission: "unit:manage",
      },
      {
        href: "/configuracoes",
        label: "Configurações",
        description: "Escolha se o estabelecimento trabalha com comissão",
        icon: SlidersHorizontal,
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
    ],
  },
];

/** As divisões com o que a pessoa pode abrir. As que ficariam vazias somem. */
export function visibleSections(profile: Profile): NavigationSection[] {
  return NAVIGATION.map((section) => ({
    ...section,
    items: section.items.filter(
      (item) => can(profile, item.permission) && (!item.commissions || profile.commissionsEnabled),
    ),
  })).filter((section) => section.items.length > 0);
}

export function isCurrent(pathname: string, href: string): boolean {
  return pathname === href || pathname.startsWith(`${href}/`);
}

/** Classes inteiras, porque o Tailwind não encontra nomes montados na hora. */
export const TONE_CLASSES: Record<Illustration, string> = {
  care: "bg-care/12 text-care",
  money: "bg-money/12 text-money",
  results: "bg-results/12 text-results",
  team: "bg-team/12 text-team",
  admin: "bg-admin/12 text-admin",
};

export const TONE_TEXT: Record<Illustration, string> = {
  care: "text-care",
  money: "text-money",
  results: "text-results",
  team: "text-team",
  admin: "text-admin",
};
