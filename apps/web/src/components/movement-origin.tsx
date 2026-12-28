"use client";

import type { CashMovement } from "@agendamento-estetica/api-client";
import Link from "next/link";
import { useSession } from "@/components/session-provider";
import { can, type PermissionCode } from "@/lib/access";
import { CASH_MOVEMENT_LABELS } from "@/lib/labels";

/** Onde cada movimentação começou, e quem pode abrir essa página. */
const ORIGINS: Partial<Record<CashMovement["type"], { path: string; permission: PermissionCode | PermissionCode[] }>> = {
  SALE_PAYMENT: { path: "/contas", permission: "sale:read" },
  SALE_REFUND: { path: "/contas", permission: "sale:read" },
  DEPOSIT: { path: "/agenda", permission: ["appointment:read", "appointment:own"] },
  CREDIT_PAYOUT: { path: "/clientes", permission: "client:read" },
};

/** Nome do que gerou o dinheiro, com link para quem pode abrir a página. */
export function MovementOrigin({ type, subjectId }: Pick<CashMovement, "type" | "subjectId">) {
  const { profile } = useSession();
  const origin = ORIGINS[type];
  const label = CASH_MOVEMENT_LABELS[type];
  if (!origin || !can(profile, origin.permission)) return label;
  return (
    <Link href={`${origin.path}/${subjectId}`} className="underline underline-offset-4">
      {label}
    </Link>
  );
}
