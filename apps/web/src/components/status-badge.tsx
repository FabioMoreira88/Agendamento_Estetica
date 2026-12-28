import { Badge } from "@/components/ui/badge";
import {
  PACKAGE_STATUS_LABELS,
  SALE_STATUS_LABELS,
  STATUS_LABELS,
  type AppointmentStatus,
  type PackageStatus,
  type SaleStatus,
} from "@/lib/labels";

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

const PACKAGE_VARIANTS = { ACTIVE: "default", EXPIRED: "destructive", FINISHED: "secondary", CANCELLED: "outline" } as const;

export function PackageStatusBadge({ status }: { status: PackageStatus }) {
  return <Badge variant={PACKAGE_VARIANTS[status]}>{PACKAGE_STATUS_LABELS[status]}</Badge>;
}
