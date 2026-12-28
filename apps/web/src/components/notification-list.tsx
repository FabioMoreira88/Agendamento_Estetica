"use client";

import { retryNotification, type Notification } from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import { toast } from "sonner";
import { useSession } from "@/components/session-provider";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { can, canInUnit } from "@/lib/access";
import { formatInstant } from "@/lib/format";
import { DELIVERY_STATUS_LABELS, describeDelivery, visibleDeliveries } from "@/lib/notifications";
import { toProblem } from "@/lib/problem";

const VARIANTS = {
  PENDING: "outline",
  SENDING: "outline",
  SENT: "secondary",
  FAILED: "destructive",
  SKIPPED: "outline",
} as const;

export function NotificationList({
  notifications,
  showClient = true,
  showUnit,
}: {
  notifications: Notification[];
  showClient?: boolean;
  showUnit?: boolean;
}) {
  const { profile } = useSession();
  const queryClient = useQueryClient();
  const retry = useMutation({
    mutationFn: async (id: string) => retryNotification({ path: { id }, throwOnError: true }),
    onSuccess: () => toast.success("O aviso voltou para a fila de envio"),
    onError: (error) => toast.error(toProblem(error).detail),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["notifications"] }),
  });

  return (
    <ul className="divide-y rounded-lg border bg-card">
      {notifications.map((notification) => {
        const { unit } = notification;
        const retryable =
          notification.deliveries.some((delivery) => delivery.retryable) &&
          canInUnit(profile, "notification:manage", unit.id);
        return (
          <li key={notification.id} className="grid gap-x-6 gap-y-3 p-4 md:grid-cols-[1fr_18rem]">
            <div>
              <p className="font-medium">
                {notification.title}
                {showClient && (
                  <>
                    {" para "}
                    {can(profile, "client:read") ? (
                      <Link href={`/clientes/${notification.clientId}`} className="underline underline-offset-4">
                        {notification.clientName}
                      </Link>
                    ) : (
                      notification.clientName
                    )}
                  </>
                )}
              </p>
              <p className="text-sm">{notification.body}</p>
              <p className="mt-1 text-sm text-muted-foreground tabular-nums">
                {formatInstant(notification.createdAt, unit.timeZone)}
                {showUnit && `, ${unit.name}`}
              </p>
            </div>
            <div className="grid content-start justify-items-start gap-2 text-sm">
              {visibleDeliveries(notification.deliveries).map((delivery) => (
                <div key={delivery.channel} className="grid justify-items-start gap-1">
                  <Badge variant={VARIANTS[delivery.status]}>{DELIVERY_STATUS_LABELS[delivery.status]}</Badge>
                  <p className="text-muted-foreground">{describeDelivery(delivery, unit.timeZone)}</p>
                </div>
              ))}
              {retryable && (
                <Button
                  variant="outline"
                  size="sm"
                  disabled={retry.isPending}
                  onClick={() => retry.mutate(notification.id)}
                >
                  Enviar de novo
                </Button>
              )}
            </div>
          </li>
        );
      })}
    </ul>
  );
}
