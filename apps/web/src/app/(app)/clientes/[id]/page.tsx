"use client";

import { getClient, updateClient, type Client } from "@agendamento-estetica/api-client";
import { maskCpf, maskPhone } from "@agendamento-estetica/masks";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ArrowLeft, Pencil } from "lucide-react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { useState } from "react";
import { toast } from "sonner";
import { LoadError, PageHeader, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { can } from "@/lib/access";
import { formatAddress, formatDay, formatPlainDate } from "@/lib/format";
import { toProblem } from "@/lib/problem";
import { ClientDialog } from "../client-dialog";
import { ClientAccount } from "./client-account";
import { ClientAppointments } from "./client-appointments";
import { ClientCredit } from "./client-credit";
import { ClientNotifications } from "./client-notifications";
import { ClientPackages } from "./client-packages";
import { ClientSales } from "./client-sales";
import { Consents } from "./consents";

export default function ClientPage() {
  const { id } = useParams<{ id: string }>();
  return (
    <RequirePermission permission="client:read">
      <Link
        href="/clientes"
        className="mb-4 inline-flex items-center gap-1.5 rounded-sm text-sm text-muted-foreground outline-none hover:text-foreground focus-visible:ring-[3px] focus-visible:ring-ring/50"
      >
        <ArrowLeft className="size-4" aria-hidden /> Clientes
      </Link>
      <ClientDetails id={id} />
    </RequirePermission>
  );
}

function ClientDetails({ id }: { id: string }) {
  const { profile } = useSession();
  const queryClient = useQueryClient();
  const [editing, setEditing] = useState(false);
  const client = useQuery({
    queryKey: ["clients", id],
    queryFn: async () => (await getClient({ path: { id }, throwOnError: true })).data,
  });
  const setActive = useMutation({
    mutationFn: ({ version, active }: Pick<Client, "version" | "active">) =>
      updateClient({ path: { id }, body: { version, active }, throwOnError: true }),
    onSuccess: (_, { active }) => toast.success(active ? "Cadastro reativado" : "Cadastro desativado"),
    onError: (error) => toast.error(toProblem(error).detail),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["clients"] }),
  });

  if (client.isError) return <LoadError error={client.error} onRetry={() => client.refetch()} />;
  if (!client.data) return <Skeleton className="h-64 w-full" />;
  const { data } = client;
  const editable = can(profile, "client:manage");

  return (
    <>
      <PageHeader title={data.name} description={`Cliente desde ${formatDay(data.createdAt)}`}>
        <div className="flex flex-wrap items-center gap-2">
          {!data.active && <Badge variant="outline">Desativado</Badge>}
          {can(profile, "health-record:manage") && (
            <Button variant="outline" asChild>
              <Link href={`/clientes/${id}/saude`}>Ficha de saúde</Link>
            </Button>
          )}
          {editable && (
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
      {data.deletionRequestedAt && (
        <p role="status" className="mb-6 rounded-lg border border-warning/40 bg-warning/10 p-4 text-sm">
          O cliente excluiu a conta do aplicativo em {formatDay(data.deletionRequestedAt)} e pediu a exclusão dos dados. O
          cadastro foi mantido porque pode ter histórico. Avalie o que ainda precisa ser guardado.
        </p>
      )}
      <div className="grid grid-cols-1 items-start gap-6 lg:grid-cols-[3fr_2fr]">
        <section aria-labelledby="dados" className="rounded-lg border bg-card p-6">
          <h2 id="dados" className="mb-4 font-semibold">
            Dados
          </h2>
          <dl className="grid gap-x-6 gap-y-4 sm:grid-cols-2">
            <Detail label="Telefone" value={data.phone && maskPhone(data.phone)} />
            <Detail label="WhatsApp" value={data.whatsapp && maskPhone(data.whatsapp)} />
            <Detail label="Avisos pelo WhatsApp" value={data.whatsappNotices ? "Aceita receber" : "Não aceitou"} />
            <Detail label="E-mail" value={data.email} />
            <Detail label="Data de nascimento" value={data.birthDate && formatPlainDate(data.birthDate)} />
            <Detail label="CPF" value={data.cpf && maskCpf(data.cpf)} />
            <Detail label="Endereço" value={formatAddress(data.address)} />
            <Detail wide label="Preferências" value={data.preferences} />
            <Detail wide label="Observações" value={data.notes} />
          </dl>
        </section>
        <Consents clientId={id} editable={editable} />
        <ClientAccount clientId={id} editable={editable} />
        {can(profile, ["appointment:read", "appointment:own"]) && (
          <ClientAppointments clientId={id} active={data.active} />
        )}
        {can(profile, "package:sell") && <ClientPackages clientId={id} active={data.active} />}
        {can(profile, "sale:read") && (
          <>
            <ClientSales clientId={id} />
            <ClientCredit clientId={id} />
          </>
        )}
        {can(profile, "notification:read") && <ClientNotifications clientId={id} />}
      </div>
      {editing && <ClientDialog client={data} onClose={() => setEditing(false)} onSaved={() => setEditing(false)} />}
    </>
  );
}

function Detail({ label, value, wide }: { label: string; value: string | undefined; wide?: boolean }) {
  return (
    <div className={wide ? "sm:col-span-2" : undefined}>
      <dt className="text-sm text-muted-foreground">{label}</dt>
      <dd className="break-words whitespace-pre-line">{value || "Não informado"}</dd>
    </div>
  );
}
