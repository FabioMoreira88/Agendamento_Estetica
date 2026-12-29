"use client";

import { deleteWaitlistEntry, listWaitlist, type WaitlistEntry } from "@agendamento-estetica/api-client";
import { maskPhone } from "@agendamento-estetica/masks";
import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Plus } from "lucide-react";
import Link from "next/link";
import { useState } from "react";
import { toast } from "sonner";
import { LoadError, PageHeader, Pagination, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { bookingHref, todayIn } from "@/lib/appointments";
import { formatDay, formatPlainDate } from "@/lib/format";
import { DAY_PERIOD_LABELS } from "@/lib/labels";
import { toProblem } from "@/lib/problem";
import { usePage } from "@/lib/use-page";
import { WaitlistDialog } from "./waitlist-dialog";

export default function WaitlistPage() {
  return (
    <RequirePermission permission="appointment:manage">
      <Waitlist />
    </RequirePermission>
  );
}

function Waitlist() {
  const { profile, unit } = useSession();
  const queryClient = useQueryClient();
  const [page, setPage] = usePage(unit?.id);
  const [creating, setCreating] = useState(false);
  const entries = useQuery({
    queryKey: ["waitlist", unit?.id, page],
    queryFn: async () =>
      (await listWaitlist({ query: { unitId: unit?.id, page, size: 20 }, throwOnError: true })).data,
    placeholderData: keepPreviousData,
  });
  const remove = useMutation({
    mutationFn: ({ id }: WaitlistEntry) => deleteWaitlistEntry({ path: { id }, throwOnError: true }),
    onSuccess: (_, { client }) => toast.success(`${client.name} saiu da lista de espera`),
    onError: (error) => toast.error(toProblem(error).detail),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["waitlist"] }),
  });

  return (
    <>
      <PageHeader
        title="Lista de espera"
        description="Quando um atendimento é cancelado, a tela dele mostra quem desta lista cabe na vaga."
      >
        <Button onClick={() => setCreating(true)}>
          <Plus /> Adicionar cliente
        </Button>
      </PageHeader>
      {entries.isError ? (
        <LoadError error={entries.error} onRetry={() => entries.refetch()} />
      ) : !entries.data ? (
        <Skeleton className="h-64 w-full" />
      ) : entries.data.items.length === 0 ? (
        <p className="rounded-lg border bg-card p-6 text-muted-foreground">Ninguém esperando por uma vaga.</p>
      ) : (
        <>
          <ul className="divide-y rounded-lg border bg-card" aria-busy={entries.isPlaceholderData}>
            {entries.data.items.map((entry) => {
              const today = todayIn(entry.unit.timeZone);
              const expired = entry.lastDate < today;
              return (
                <li key={entry.id} className="flex flex-wrap items-center justify-between gap-x-6 gap-y-3 p-4">
                  <div className="min-w-0">
                    <p className="font-medium">
                      {entry.client.name}
                      {entry.client.phone && (
                        <span className="ml-2 font-normal text-muted-foreground tabular-nums">{maskPhone(entry.client.phone)}</span>
                      )}
                    </p>
                    <p className="text-sm">
                      {entry.service.name} com {entry.professional?.name ?? "qualquer profissional"}
                    </p>
                    <p className="text-sm text-muted-foreground tabular-nums">
                      {expired ? "Prazo encerrado em " : `${formatPlainDate(entry.firstDate)} a `}
                      {formatPlainDate(entry.lastDate)}. {DAY_PERIOD_LABELS[entry.dayPeriod]}.
                    </p>
                    {entry.notes && <p className="text-sm text-muted-foreground">{entry.notes}</p>}
                    <p className="text-sm text-muted-foreground">
                      {!unit && profile.units.length > 1 && `${entry.unit.name}. `}Na lista desde{" "}
                      {formatDay(entry.createdAt)}
                    </p>
                  </div>
                  <div className="flex gap-2">
                    <Button
                      variant="ghost"
                      size="sm"
                      aria-label={`Remover ${entry.client.name}`}
                      disabled={remove.isPending}
                      onClick={() => remove.mutate(entry)}
                    >
                      Remover
                    </Button>
                    <Button variant="outline" size="sm" asChild>
                      <Link
                        aria-label={`Agendar ${entry.client.name}`}
                        href={bookingHref({
                          unitId: entry.unit.id,
                          clientId: entry.client.id,
                          serviceId: entry.service.id,
                          professionalId: entry.professional?.id,
                          startsAt: entry.firstDate < today ? today : entry.firstDate,
                          waitlistEntryId: entry.id,
                        })}
                      >
                        Agendar
                      </Link>
                    </Button>
                  </div>
                </li>
              );
            })}
          </ul>
          <Pagination {...entries.data} onChange={setPage} />
        </>
      )}
      {creating && <WaitlistDialog onClose={() => setCreating(false)} />}
    </>
  );
}
