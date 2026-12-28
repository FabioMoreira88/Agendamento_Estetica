"use client";

import { listNotifications } from "@agendamento-estetica/api-client";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { useId, useState } from "react";
import { OptionFilter } from "@/components/filters";
import { NotificationList } from "@/components/notification-list";
import { LoadError, PageHeader, Pagination, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Skeleton } from "@/components/ui/skeleton";
import { can, canEverywhere } from "@/lib/access";
import {
  DELIVERY_STATUS_LABELS,
  NOTIFICATION_LABELS,
  type DeliveryStatus,
  type NotificationType,
} from "@/lib/notifications";
import { usePage } from "@/lib/use-page";
import { SettingsDialog } from "./settings-dialog";
import { WhatsAppTextsDialog } from "./whatsapp-texts-dialog";

const TYPES = Object.entries(NOTIFICATION_LABELS).map(([id, name]) => ({ id, name }));
const STATUSES = Object.entries(DELIVERY_STATUS_LABELS)
  .filter(([id]) => id !== "SENDING")
  .map(([id, name]) => ({ id, name }));

export default function NotificationsPage() {
  return (
    <RequirePermission permission="notification:read">
      <Notifications />
    </RequirePermission>
  );
}

function Notifications() {
  const { profile, unit } = useSession();
  const id = useId();
  const [filters, setFilters] = useState<{
    type?: NotificationType;
    status?: DeliveryStatus;
    from: string;
    to: string;
  }>({ from: "", to: "" });
  const [configuring, setConfiguring] = useState(false);
  const [reviewing, setReviewing] = useState(false);
  const [page, setPage] = usePage(unit?.id);
  const change = (update: Partial<typeof filters>) => {
    setFilters({ ...filters, ...update });
    setPage(0);
  };
  const query = {
    unitId: unit?.id,
    type: filters.type,
    status: filters.status,
    from: filters.from || undefined,
    to: filters.to || undefined,
  };
  const notifications = useQuery({
    queryKey: ["notifications", query, page],
    queryFn: async ({ signal }) =>
      (await listNotifications({ query: { ...query, page, size: 20 }, signal, throwOnError: true })).data,
    placeholderData: keepPreviousData,
    staleTime: 0,
  });

  return (
    <>
      <PageHeader
        title="Avisos"
        description="Cada aviso é criado sozinho, uma vez só, quando algo acontece com um cliente."
      >
        <div className="flex flex-wrap gap-2">
          {canEverywhere(profile, "notification:manage") && (
            <Button variant="outline" onClick={() => setReviewing(true)}>
              Textos do WhatsApp
            </Button>
          )}
          {can(profile, "notification:manage") && (
            <Button variant="outline" onClick={() => setConfiguring(true)}>
              Configurar avisos
            </Button>
          )}
        </div>
      </PageHeader>
      <div className="mb-4 flex flex-wrap items-end gap-3">
        <OptionFilter
          label="Aviso"
          options={TYPES}
          value={filters.type}
          onChange={(type) => change({ type: type as NotificationType | undefined })}
        />
        <OptionFilter
          label="Situação"
          options={STATUSES}
          value={filters.status}
          onChange={(status) => change({ status: status as DeliveryStatus | undefined })}
        />
        <div>
          <Label htmlFor={`${id}-from`} className="mb-1.5">
            De
          </Label>
          <Input
            id={`${id}-from`}
            type="date"
            className="bg-background"
            max={filters.to || undefined}
            value={filters.from}
            onChange={(event) => change({ from: event.target.value })}
          />
        </div>
        <div>
          <Label htmlFor={`${id}-to`} className="mb-1.5">
            Até
          </Label>
          <Input
            id={`${id}-to`}
            type="date"
            className="bg-background"
            min={filters.from || undefined}
            value={filters.to}
            onChange={(event) => change({ to: event.target.value })}
          />
        </div>
      </div>
      {notifications.isError ? (
        <LoadError error={notifications.error} onRetry={() => notifications.refetch()} />
      ) : !notifications.data ? (
        <Skeleton className="h-64 w-full" />
      ) : notifications.data.items.length === 0 ? (
        <p className="rounded-lg border bg-card p-6 text-muted-foreground">Nenhum aviso com estes filtros.</p>
      ) : (
        <div aria-busy={notifications.isPlaceholderData}>
          <NotificationList
            notifications={notifications.data.items}
            showUnit={!unit && profile.units.length > 1}
          />
          <Pagination {...notifications.data} onChange={setPage} />
        </div>
      )}
      {reviewing && <WhatsAppTextsDialog onClose={() => setReviewing(false)} />}
      {configuring && <SettingsDialog onClose={() => setConfiguring(false)} />}
    </>
  );
}
