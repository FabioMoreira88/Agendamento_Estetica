"use client";

import {
  createResourceType,
  listResources,
  updateResource,
  updateResourceType,
  type Resource,
} from "@agendamento-estetica/api-client";
import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Plus } from "lucide-react";
import { useState } from "react";
import { toast } from "sonner";
import { LabelsDialog } from "@/components/labels-dialog";
import { LoadError, PageHeader, Pagination, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { Skeleton } from "@/components/ui/skeleton";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { canEverywhere, canInUnit } from "@/lib/access";
import { resourceTypesQuery } from "@/lib/catalog";
import { toProblem } from "@/lib/problem";
import { ResourceDialog } from "./resource-dialog";

const EVERY_UNIT = "todas";

export default function ResourcesPage() {
  return (
    <RequirePermission permission="catalog:read">
      <Resources />
    </RequirePermission>
  );
}

function Resources() {
  const { profile } = useSession();
  const queryClient = useQueryClient();
  const [unitId, setUnitId] = useState(EVERY_UNIT);
  const [page, setPage] = useState(0);
  const [dialog, setDialog] = useState<{ resource?: Resource } | "types">();
  const editableUnits = profile.units.filter((unit) => canInUnit(profile, "resource:manage", unit.id));
  const types = useQuery(resourceTypesQuery);
  const resources = useQuery({
    queryKey: ["resources", unitId, page],
    queryFn: async () =>
      (
        await listResources({
          query: { unitId: unitId === EVERY_UNIT ? undefined : unitId, page, size: 20 },
          throwOnError: true,
        })
      ).data,
    placeholderData: keepPreviousData,
  });
  const setActive = useMutation({
    mutationFn: (resource: Resource) =>
      updateResource({
        path: { id: resource.id },
        body: { version: resource.version, active: !resource.active },
        throwOnError: true,
      }),
    onSuccess: (_, { name, active }) => toast.success(`${name}: cadastro ${active ? "desativado" : "reativado"}`),
    onError: (error) => toast.error(toProblem(error).detail),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["resources"] }),
  });
  const failed = [types, resources].find((result) => result.isError);

  return (
    <>
      <PageHeader
        title="Salas e equipamentos"
        description="Cada um atende uma pessoa por vez. O serviço diz de que tipo precisa."
      >
        <div className="flex flex-wrap gap-2">
          {types.data && canEverywhere(profile, "catalog:manage") && (
            <Button variant="outline" onClick={() => setDialog("types")}>
              Tipos
            </Button>
          )}
          {types.data?.some((type) => type.active) && editableUnits.length > 0 && (
            <Button onClick={() => setDialog({})}>
              <Plus /> Nova sala ou equipamento
            </Button>
          )}
        </div>
      </PageHeader>
      {profile.units.length > 1 && (
        <Select
          value={unitId}
          onValueChange={(value) => {
            setUnitId(value);
            setPage(0);
          }}
        >
          <SelectTrigger aria-label="Unidade" className="mb-4 bg-background">
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value={EVERY_UNIT}>Todas as unidades</SelectItem>
            {profile.units.map((unit) => (
              <SelectItem key={unit.id} value={unit.id}>
                {unit.name}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
      )}

      {failed ? (
        <LoadError error={failed.error} onRetry={() => failed.refetch()} />
      ) : !resources.data || !types.data ? (
        <Skeleton className="h-64 w-full" />
      ) : resources.data.items.length === 0 ? (
        <p className="rounded-lg border bg-card p-6 text-muted-foreground">
          {types.data.some((type) => type.active)
            ? "Nenhuma sala ou equipamento cadastrado."
            : "Comece pelos tipos, como Sala de massagem ou Aparelho de laser. Depois cadastre o que cada unidade tem."}
        </p>
      ) : (
        <>
          <div className="rounded-lg border bg-card" aria-busy={resources.isPlaceholderData}>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead className="pl-4">Nome</TableHead>
                  <TableHead>Tipo</TableHead>
                  <TableHead>Unidade</TableHead>
                  <TableHead className="pr-4">
                    <span className="sr-only">Ações</span>
                  </TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {resources.data.items.map((resource) => (
                  <TableRow key={resource.id}>
                    <TableCell className="pl-4 whitespace-normal">
                      <span className="font-medium">{resource.name}</span>
                      {!resource.active && (
                        <Badge variant="outline" className="ml-2">
                          Desativado
                        </Badge>
                      )}
                    </TableCell>
                    <TableCell className="whitespace-normal">{resource.type.name}</TableCell>
                    <TableCell className="whitespace-normal">{resource.unitName}</TableCell>
                    <TableCell className="pr-4 text-right">
                      {canInUnit(profile, "resource:manage", resource.unitId) && (
                        <>
                          <Button
                            variant="ghost"
                            size="sm"
                            aria-label={`Editar ${resource.name}`}
                            onClick={() => setDialog({ resource })}
                          >
                            Editar
                          </Button>
                          <Button
                            variant="ghost"
                            size="sm"
                            aria-label={`${resource.active ? "Desativar" : "Reativar"} ${resource.name}`}
                            disabled={setActive.isPending}
                            onClick={() => setActive.mutate(resource)}
                          >
                            {resource.active ? "Desativar" : "Reativar"}
                          </Button>
                        </>
                      )}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </div>
          <Pagination {...resources.data} onChange={setPage} />
        </>
      )}
      {types.data && dialog === "types" && (
        <LabelsDialog
          title="Tipos de sala e equipamento"
          description="O serviço exige um tipo, e não uma sala específica. Um tipo em uso não pode ser desativado."
          newLabel="Novo tipo"
          labels={types.data}
          queryKeys={["resource-types", "resources", "services"]}
          create={(body) => createResourceType({ body, throwOnError: true })}
          update={(id, body) => updateResourceType({ path: { id }, body, throwOnError: true })}
          onClose={() => setDialog(undefined)}
        />
      )}
      {types.data && typeof dialog === "object" && (
        <ResourceDialog
          resource={dialog.resource}
          units={editableUnits}
          types={types.data.filter((type) => type.active)}
          onClose={() => setDialog(undefined)}
        />
      )}
    </>
  );
}
