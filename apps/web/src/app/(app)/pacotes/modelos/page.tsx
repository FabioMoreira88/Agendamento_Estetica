"use client";

import { listPackageTemplates, type PackageTemplate } from "@agendamento-estetica/api-client";
import { useQuery } from "@tanstack/react-query";
import { Plus } from "lucide-react";
import { useState } from "react";
import { BackLink } from "@/components/back-link";
import { LoadError, PageHeader, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { can } from "@/lib/access";
import { formatMoney } from "@/lib/format";
import { describeTemplate } from "@/lib/packages";
import { TemplateDialog } from "./template-dialog";

export default function TemplatesPage() {
  return (
    <RequirePermission permission="package:sell">
      <BackLink href="/pacotes">Pacotes</BackLink>
      <Templates />
    </RequirePermission>
  );
}

function Templates() {
  const { profile } = useSession();
  const [editing, setEditing] = useState<PackageTemplate | "new">();
  const manages = can(profile, "package:manage");
  const templates = useQuery({
    queryKey: ["packages", "templates"],
    queryFn: async () => (await listPackageTemplates({ throwOnError: true })).data,
  });

  return (
    <>
      <PageHeader
        title="Pacotes oferecidos"
        description="Valem em todas as unidades. Mudar um deles não altera os que já foram vendidos."
      >
        {manages && (
          <Button onClick={() => setEditing("new")}>
            <Plus /> Novo pacote
          </Button>
        )}
      </PageHeader>
      {templates.isError ? (
        <LoadError error={templates.error} onRetry={() => templates.refetch()} />
      ) : !templates.data ? (
        <Skeleton className="h-64 w-full" />
      ) : templates.data.length === 0 ? (
        <p className="rounded-lg border bg-card p-6 text-muted-foreground">Nenhum pacote cadastrado.</p>
      ) : (
        <ul className="divide-y rounded-lg border bg-card">
          {templates.data.map((template) => (
            <li key={template.id} className="flex flex-wrap items-start justify-between gap-x-6 gap-y-3 p-4">
              <div className="min-w-48 grow basis-0">
                <p className="flex flex-wrap items-center gap-2 font-medium break-words">
                  {template.name}
                  {!template.active ? (
                    <Badge variant="outline">Desativado</Badge>
                  ) : (
                    !template.sellable && <Badge variant="destructive">Tem serviço desativado</Badge>
                  )}
                </p>
                <p className="text-sm break-words">{describeTemplate(template.items)}</p>
                <p className="text-sm text-muted-foreground tabular-nums">Validade de {template.validityDays} dias</p>
              </div>
              <div className="text-right tabular-nums">
                <p className="font-medium">{formatMoney(template.price)}</p>
                {template.regularPrice > template.price && (
                  <p className="text-sm text-muted-foreground">Avulso: {formatMoney(template.regularPrice)}</p>
                )}
              </div>
              {manages && (
                <Button
                  variant="outline"
                  size="sm"
                  aria-label={`Editar ${template.name}`}
                  onClick={() => setEditing(template)}
                >
                  Editar
                </Button>
              )}
            </li>
          ))}
        </ul>
      )}
      {editing && (
        <TemplateDialog template={editing === "new" ? undefined : editing} onClose={() => setEditing(undefined)} />
      )}
    </>
  );
}
