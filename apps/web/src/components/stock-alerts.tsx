import type { StockItem } from "@agendamento-estetica/api-client";
import { Badge } from "@/components/ui/badge";
import { STOCK_ALERT_LABELS } from "@/lib/labels";
import { mainAlerts } from "@/lib/stock";

export function StockAlerts({ alerts }: Pick<StockItem, "alerts">) {
  return mainAlerts(alerts).map((alert) => (
    <Badge key={alert} variant={alert === "BELOW_MINIMUM" ? "secondary" : "destructive"}>
      {STOCK_ALERT_LABELS[alert]}
    </Badge>
  ));
}
