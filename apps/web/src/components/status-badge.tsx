import { Badge } from "@/components/ui/badge";
import { SALE_STATUS_LABELS, STATUS_LABELS, type AppointmentStatus, type SaleStatus } from "@/lib/labels";

const VARIANTS = {
  PENDING: "outline",
  CONFIRMED: "secondary",
  IN_PROGRESS: "default",
  COMPLETED: "secondary",
  CANCELLED: "outline",
  NO_SHOW: "destructive",
} as const;

export function StatusBadge({ status }: { status: AppointmentStatus }) {
  return <Badge variant={VARIANTS[status]}>{STATUS_LABELS[status]}</Badge>;
}

const SALE_VARIANTS = { DUE: "outline", PARTIAL: "outline", PAID: "secondary" } as const;

export function SaleStatusBadge({ status }: { status: SaleStatus }) {
  return <Badge variant={SALE_VARIANTS[status]}>{SALE_STATUS_LABELS[status]}</Badge>;
}
