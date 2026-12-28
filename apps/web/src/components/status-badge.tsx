import { Badge } from "@/components/ui/badge";
import { STATUS_LABELS, type AppointmentStatus } from "@/lib/labels";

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
