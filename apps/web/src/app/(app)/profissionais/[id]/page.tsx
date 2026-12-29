"use client";

import { getProfessional, updateProfessional, type Professional } from "@agendamento-estetica/api-client";
import { maskPhone } from "@agendamento-estetica/masks";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ArrowLeft, Pencil } from "lucide-react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { useState } from "react";
import { toast } from "sonner";
import { LoadError, PageHeader, RequirePermission } from "@/components/page";
import { ScheduleBlocks } from "@/components/schedule-blocks";
import { useSession } from "@/components/session-provider";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { canInUnit } from "@/lib/access";
import { BOND_LABELS, DAY_LABELS } from "@/lib/labels";
import { toProblem } from "@/lib/problem";
import { workDays } from "@/lib/schedule";
import { ProfessionalDialog } from "../professional-dialog";
import { ScheduleDialog } from "./schedule-dialog";

export default function ProfessionalPage() {
  const { id } = useParams<{ id: string }>();
  return (
    <RequirePermission permission="professional:read">
      <Link
        href="/profissionais"
        className="mb-4 inline-flex items-center gap-1.5 rounded-sm text-sm text-muted-foreground outline-none hover:text-foreground focus-visible:ring-[3px] focus-visible:ring-ring/50"
      >
        <ArrowLeft className="size-4" aria-hidden /> Profissionais
      </Link>
      <ProfessionalDetails id={id} />
    </RequirePermission>
  );
}

function ProfessionalDetails({ id }: { id: string }) {
  const { profile } = useSession();
  const queryClient = useQueryClient();
  const [editing, setEditing] = useState(false);
  const professional = useQuery({
    queryKey: ["professionals", id],
    queryFn: async () => (await getProfessional({ path: { id }, throwOnError: true })).data,
  });
  const setActive = useMutation({
    mutationFn: ({ version, active }: Pick<Professional, "version" | "active">) =>
      updateProfessional({ path: { id }, body: { version, active }, throwOnError: true }),
    onSuccess: (_, { active }) => toast.success(active ? "Cadastro reativado" : "Cadastro desativado"),
    onError: (error) => toast.error(toProblem(error).detail),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["professionals"] }),
  });

  if (professional.isError) return <LoadError error={professional.error} onRetry={() => professional.refetch()} />;
  if (!professional.data) return <Skeleton className="h-64 w-full" />;
  const { data } = professional;
  const seesContact = data.units.some((unit) => canInUnit(profile, "professional:manage", unit.id));

  return (
    <>
      <PageHeader title={data.name} description={data.specialties}>
        <div className="flex items-center gap-2">
          {!data.active && <Badge variant="outline">Desativado</Badge>}
          {data.editable && (
            <>
              <Button
                variant="outline"
                disabled={setActive.isPending}
                onClick={() => setActive.mutate({ version: data.version, active: !data.active })}
              >
                {data.active ? "Desativar" : "Reativar"}
              </Button>
              <Button onClick={() => setEditing(true)}>
                <Pencil /> Editar
              </Button>
            </>
          )}
        </div>
      </PageHeader>
      <div className="grid grid-cols-1 items-start gap-6 lg:grid-cols-2">
        <WorkSchedule professional={data} />
        <section aria-labelledby="dados" className="rounded-lg border bg-card p-6">
          <h2 id="dados" className="mb-4 font-semibold">
            Cadastro
          </h2>
          <dl className="grid gap-4">
            {seesContact && (
              <>
                <Detail label="Telefone" value={data.phone && maskPhone(data.phone)} />
                <Detail label="E-mail" value={data.email} />
                <Detail label="Vínculo" value={data.bond && BOND_LABELS[data.bond]} />
                <Detail label="Acesso ao sistema" value={data.user?.name ?? "Não entra no sistema"} />
              </>
            )}
            <Detail
              label="Serviços que realiza"
              value={data.services.map(({ name, active }) => (active ? name : `${name} (desativado)`)).join("\n")}
            />
          </dl>
        </section>
        <ScheduleBlocks className="lg:col-span-2" professional={data} />
      </div>
      {editing && (
        <ProfessionalDialog professional={data} onClose={() => setEditing(false)} onSaved={() => setEditing(false)} />
      )}
    </>
  );
}

function WorkSchedule({ professional }: { professional: Professional }) {
  const { profile } = useSession();
  const [editing, setEditing] = useState<Professional["units"][number]>();
  return (
    <section aria-labelledby="horarios" className="rounded-lg border bg-card p-6">
      <h2 id="horarios" className="mb-4 font-semibold">
        Horários de trabalho
      </h2>
      <ul className="grid gap-6">
        {professional.units.map((unit) => {
          const days = workDays(professional.schedule, unit.id);
          return (
            <li key={unit.id}>
              <div className="flex items-center justify-between gap-4">
                <h3 className="font-medium">{unit.name}</h3>
                {canInUnit(profile, "professional:manage", unit.id) && (
                  <Button
                    variant="outline"
                    size="sm"
                    aria-label={`Editar horários em ${unit.name}`}
                    onClick={() => setEditing(unit)}
                  >
                    Editar horários
                  </Button>
                )}
              </div>
              {days.length === 0 ? (
                <p className="mt-2 text-sm text-muted-foreground">Nenhum horário definido.</p>
              ) : (
                <dl className="mt-2 grid grid-cols-[auto_1fr] gap-x-6 gap-y-1 text-sm">
                  {days.map(({ day, periods }) => (
                    <div key={day} className="contents">
                      <dt className="text-muted-foreground">{DAY_LABELS[day]}</dt>
                      <dd className="tabular-nums">
                        {periods.map(({ startsAt, endsAt }) => `${startsAt} às ${endsAt}`).join(", ")}
                      </dd>
                    </div>
                  ))}
                </dl>
              )}
            </li>
          );
        })}
      </ul>
      {editing && (
        <ScheduleDialog professional={professional} unit={editing} onClose={() => setEditing(undefined)} />
      )}
    </section>
  );
}

function Detail({ label, value }: { label: string; value: string | undefined }) {
  return (
    <div>
      <dt className="text-sm text-muted-foreground">{label}</dt>
      <dd className="break-words whitespace-pre-line">{value || "Não informado"}</dd>
    </div>
  );
}
