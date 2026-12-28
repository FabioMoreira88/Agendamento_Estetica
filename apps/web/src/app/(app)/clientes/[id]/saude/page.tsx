"use client";

import {
  eraseHealthRecord,
  openHealthRecord,
  type HealthRecord,
  type HealthRecordVersion,
} from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Pencil } from "lucide-react";
import { useParams, useSearchParams } from "next/navigation";
import { Suspense, useState } from "react";
import { toast } from "sonner";
import { BackLink } from "@/components/back-link";
import { LoadError, PageHeader, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from "@/components/ui/alert-dialog";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { can, HEALTH_RECORD } from "@/lib/access";
import { PREGNANCY_LABELS } from "@/lib/labels";
import { toProblem } from "@/lib/problem";
import { HealthRecordForm } from "./health-record-form";

const WHEN = new Intl.DateTimeFormat("pt-BR", { dateStyle: "short", timeStyle: "short" });

export default function HealthRecordPage() {
  return (
    <RequirePermission permission={HEALTH_RECORD}>
      <Suspense>
        <Content />
      </Suspense>
    </RequirePermission>
  );
}

function Content() {
  const { id } = useParams<{ id: string }>();
  const appointmentId = useSearchParams().get("atendimento");
  const { profile } = useSession();
  // Cada consulta vira um registro de leitura, então só abrir a página consulta. Nada fica guardado depois.
  const record = useQuery({
    queryKey: ["health-record", id],
    queryFn: async () => (await openHealthRecord({ path: { clientId: id }, throwOnError: true })).data,
    staleTime: Infinity,
    gcTime: 0,
    refetchOnWindowFocus: false,
    refetchOnReconnect: false,
  });
  return (
    <>
      {appointmentId ? (
        <BackLink href={`/agenda/${encodeURIComponent(appointmentId)}`}>Agendamento</BackLink>
      ) : (
        can(profile, "client:read") && <BackLink href={`/clientes/${id}`}>Cliente</BackLink>
      )}
      {record.isError ? (
        <LoadError error={record.error} onRetry={() => record.refetch()} />
      ) : !record.data ? (
        <Skeleton className="h-64 w-full" />
      ) : (
        <Record record={record.data} />
      )}
    </>
  );
}

function Record({ record }: { record: HealthRecord }) {
  const { client, consented, versions, erasable } = record;
  const queryClient = useQueryClient();
  const [editing, setEditing] = useState(false);
  const [erasing, setErasing] = useState(false);
  const [current, ...previous] = versions;
  const key = ["health-record", client.id];
  const erase = useMutation({
    mutationFn: () => eraseHealthRecord({ path: { clientId: client.id }, throwOnError: true }),
    onSuccess: () => {
      toast.success("Ficha de saúde apagada");
      queryClient.setQueryData<HealthRecord>(key, { client, consented, versions: [], erasable: false });
    },
    onError: (error) => toast.error(toProblem(error).detail),
  });

  return (
    <>
      <PageHeader
        title="Ficha de saúde"
        description={`${client.name}. Cada abertura desta página fica registrada na auditoria.`}
      >
        <div className="flex flex-wrap gap-2">
          {erasable && (
            <Button variant="outline" disabled={erase.isPending} onClick={() => setErasing(true)}>
              Apagar ficha
            </Button>
          )}
          {consented && !editing && (
            <Button onClick={() => setEditing(true)}>
              <Pencil /> {current ? "Atualizar" : "Preencher"}
            </Button>
          )}
        </div>
      </PageHeader>
      {!consented ? (
        <p className="max-w-prose rounded-lg border bg-card p-6">
          O cliente ainda não autorizou guardar dados de saúde ou retirou a autorização. Quem cuida do cadastro registra
          o aceite do termo Dados de saúde na página do cliente.
        </p>
      ) : editing ? (
        <HealthRecordForm
          clientId={client.id}
          current={current}
          onClose={() => setEditing(false)}
          onSaved={(saved) => {
            queryClient.setQueryData(key, saved);
            setEditing(false);
          }}
        />
      ) : current ? (
        <section aria-label="Ficha atual" className="rounded-lg border bg-card p-6">
          <Answers version={current} />
        </section>
      ) : (
        <p className="rounded-lg border bg-card p-6 text-muted-foreground">Ficha ainda não preenchida.</p>
      )}
      {!editing && previous.length > 0 && (
        <section aria-labelledby="anteriores" className="mt-6">
          <h2 id="anteriores" className="mb-3 font-semibold">
            Versões anteriores
          </h2>
          <div className="divide-y rounded-lg border bg-card">
            {previous.map((version) => (
              <details key={version.version} className="p-4">
                <summary className="cursor-pointer rounded-sm outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50">
                  {describeVersion(version)}
                </summary>
                <div className="mt-4">
                  <Answers version={version} />
                </div>
              </details>
            ))}
          </div>
        </section>
      )}
      <AlertDialog open={erasing} onOpenChange={setErasing}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Apagar a ficha de saúde de {client.name}?</AlertDialogTitle>
            <AlertDialogDescription>
              Todas as versões são apagadas de vez. Faça isso só a pedido do cliente. A auditoria guarda quem apagou e
              quando, sem o conteúdo.
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>Cancelar</AlertDialogCancel>
            <AlertDialogAction onClick={() => erase.mutate()}>Apagar de vez</AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </>
  );
}

function describeVersion({ recordedAt, recordedBy }: HealthRecordVersion): string {
  const when = WHEN.format(new Date(recordedAt));
  return recordedBy ? `${when}, por ${recordedBy}` : when;
}

function Answers({ version }: { version: HealthRecordVersion }) {
  const answers = {
    Alergias: version.allergies,
    "Medicamentos em uso": version.medications,
    "Doenças e condições de saúde": version.conditions,
    "Cirurgias e procedimentos recentes": version.procedures,
    "Gestação ou amamentação": version.pregnancy && PREGNANCY_LABELS[version.pregnancy],
    "Outros cuidados": version.careNotes,
  };
  return (
    <>
      <dl className="grid gap-x-6 gap-y-4 sm:grid-cols-2">
        {Object.entries(answers).map(([label, value]) => (
          <div key={label}>
            <dt className="text-sm text-muted-foreground">{label}</dt>
            <dd className="break-words whitespace-pre-line">{value || "Não perguntado"}</dd>
          </div>
        ))}
      </dl>
      <p className="mt-4 text-sm text-muted-foreground">Salva em {describeVersion(version)}</p>
    </>
  );
}
