import type { Payable } from "@agendamento-estetica/api-client";
import { Badge } from "@/components/ui/badge";
import { PAYABLE_STATUS_LABELS } from "@/lib/labels";

export function PayableStatusBadge({ payable: { status, overdue } }: { payable: Payable }) {
  if (overdue) return <Badge variant="destructive">Vencida</Badge>;
  return <Badge variant={status === "PAID" ? "secondary" : "outline"}>{PAYABLE_STATUS_LABELS[status]}</Badge>;
}
