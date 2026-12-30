"use client";

import {
  createServiceCategory,
  listServices,
  updateService,
  updateServiceCategory,
  type Service,
} from "@agendamento-estetica/api-client";
import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Plus } from "lucide-react";
import { useDeferredValue, useState } from "react";
import { toast } from "sonner";
import { LabelsDialog } from "@/components/labels-dialog";
import { LoadError, PageHeader, Pagination, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { Skeleton } from "@/components/ui/skeleton";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { canEverywhere } from "@/lib/access";
import { resourceTypesQuery, serviceCategoriesQuery } from "@/lib/catalog";
import { formatCommission, formatDuration, formatMoney } from "@/lib/format";
import { toProblem } from "@/lib/problem";
import { ProductsDialog } from "./products-dialog";
import { ServiceDialog } from "./service-dialog";

const EVERY_CATEGORY = "todas";

export default function ServicesPage() {
  return (
    <RequirePermission permission="catalog:read">
      <Services />
    </RequirePermission>
  );
}

function Services() {
  const { profile } = useSession();
  const manager = canEverywhere(profile, "catalog:manage");
  const stocks = canEverywhere(profile, "stock:manage");
  const queryClient = useQueryClient();
  const [search, setSearch] = useState("");
  const [category, setCategory] = useState(EVERY_CATEGORY);
  const [status, setStatus] = useState("ativos");
  const [page, setPage] = useState(0);
  const [consuming, setConsuming] = useState<Service>();
  const [dialog, setDialog] = useState<{ service?: Service } | "categories">();
  const query = {
    search: useDeferredValue(search.trim()) || undefined,
    categoryId: category === EVERY_CATEGORY ? undefined : category,
    active: status === "todos" ? undefined : status === "ativos",
  };
  const categories = useQuery(serviceCategoriesQuery);
  const types = useQuery({ ...resourceTypesQuery, enabled: manager });
  const services = useQuery({
    queryKey: ["services", query, page],
    queryFn: async ({ signal }) =>
      (await listServices({ query: { ...query, page, size: 20 }, signal, throwOnError: true })).data,
    placeholderData: keepPreviousData,
  });
  const setActive = useMutation({
    mutationFn: (service: Service) =>
      updateService({
        path: { id: service.id },
        body: { version: service.version, active: !service.active },
        throwOnError: true,
      }),
    onSuccess: (_, service) => toast.success(`${service.name}: serviço ${service.active ? "desativado" : "reativado"}`),
    onError: (error) => toast.error(toProblem(error).detail),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["services"] }),
  });
  const failed = [categories, types, services].find((result) => result.isError);

  return (
    <>
      <PageHeader title="Serviços" description="A duração e o preço valem para todas as unidades.">
        {manager && categories.data && types.data && (
          <div className="flex flex-wrap gap-2">
            <Button variant="outline" onClick={() => setDialog("categories")}>
              Categorias
            </Button>
            <Button onClick={() => setDialog({})}>
              <Plus /> Novo serviço
            </Button>
          </div>
        )}
      </PageHeader>
      <div className="mb-4 flex flex-wrap gap-2">
        <Input
          type="search"
          aria-label="Buscar por nome"
          placeholder="Nome do serviço"
          className="bg-background sm:max-w-xs"
          maxLength={100}
          value={search}
          onChange={(event) => {
            setSearch(event.target.value);
            setPage(0);
          }}
        />
        <Select
          value={category}
          onValueChange={(value) => {
            setCategory(value);
            setPage(0);
          }}
        >
          <SelectTrigger aria-label="Categoria" className="bg-background">
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value={EVERY_CATEGORY}>Todas as categorias</SelectItem>
            {categories.data?.map(({ id, name }) => (
              <SelectItem key={id} value={id}>
                {name}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
        <Select
          value={status}
          onValueChange={(value) => {
            setStatus(value);
            setPage(0);
          }}
        >
          <SelectTrigger aria-label="Situação" className="bg-background">
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value="ativos">Ativos</SelectItem>
            <SelectItem value="desativados">Desativados</SelectItem>
            <SelectItem value="todos">Ativos e desativados</SelectItem>
          </SelectContent>
        </Select>
      </div>

      {failed ? (
        <LoadError error={failed.error} onRetry={() => failed.refetch()} />
      ) : !services.data ? (
        <Skeleton className="h-64 w-full" />
      ) : services.data.items.length === 0 ? (
        <p className="rounded-lg border bg-card p-6 text-muted-foreground">Nenhum serviço com estes filtros.</p>
      ) : (
        <>
          <div className="rounded-lg border bg-card" aria-busy={services.isPlaceholderData}>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead className="pl-4">Serviço</TableHead>
                  <TableHead>Duração</TableHead>
                  <TableHead>Exige</TableHead>
                  <TableHead className="text-right">Preço</TableHead>
                  {manager && (
                    <>
                      {profile.commissionsEnabled && <TableHead className="text-right">Comissão</TableHead>}
                      <TableHead className="pr-4">
                        <span className="sr-only">Ações</span>
                      </TableHead>
                    </>
                  )}
                </TableRow>
              </TableHeader>
              <TableBody>
                {services.data.items.map((service) => (
                  <TableRow key={service.id}>
                    <TableCell className="min-w-48 pl-4 whitespace-normal">
                      <span className="font-medium">{service.name}</span>
                      {!service.active && (
                        <Badge variant="outline" className="ml-2">
                          Desativado
                        </Badge>
                      )}
                      <span className="block text-muted-foreground">
                        {service.category.name}
                        {!service.onlineBooking && ", só pela recepção"}
                      </span>
                    </TableCell>
                    <TableCell>
                      {formatDuration(service.durationMinutes)}
                      {service.bufferMinutes > 0 && (
                        <span className="block text-muted-foreground">
                          + {formatDuration(service.bufferMinutes)} de intervalo
                        </span>
                      )}
                    </TableCell>
                    <TableCell className="whitespace-normal">
                      {service.resourceTypes.map(({ name }) => name).join(", ")}
                    </TableCell>
                    <TableCell className="text-right tabular-nums">{formatMoney(service.price)}</TableCell>
                    {manager && (
                      <>
                        {profile.commissionsEnabled && (
                          <TableCell className="text-right tabular-nums">{formatCommission(service.costs)}</TableCell>
                        )}
                        <TableCell className="pr-4 text-right">
                          {stocks && (
                            <Button
                              variant="ghost"
                              size="sm"
                              aria-label={`Produtos usados em ${service.name}`}
                              onClick={() => setConsuming(service)}
                            >
                              Produtos
                            </Button>
                          )}
                          <Button
                            variant="ghost"
                            size="sm"
                            aria-label={`Editar ${service.name}`}
                            onClick={() => setDialog({ service })}
                          >
                            Editar
                          </Button>
                          <Button
                            variant="ghost"
                            size="sm"
                            aria-label={`${service.active ? "Desativar" : "Reativar"} ${service.name}`}
                            disabled={setActive.isPending}
                            onClick={() => setActive.mutate(service)}
                          >
                            {service.active ? "Desativar" : "Reativar"}
                          </Button>
                        </TableCell>
                      </>
                    )}
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </div>
          <Pagination {...services.data} onChange={setPage} />
        </>
      )}
      {consuming && <ProductsDialog service={consuming} onClose={() => setConsuming(undefined)} />}
      {categories.data && dialog === "categories" && (
        <LabelsDialog
          title="Categorias de serviços"
          description="Uma categoria com serviços ativos não pode ser desativada."
          newLabel="Nova categoria"
          labels={categories.data}
          queryKeys={["service-categories", "services"]}
          create={(body) => createServiceCategory({ body, throwOnError: true })}
          update={(id, body) => updateServiceCategory({ path: { id }, body, throwOnError: true })}
          onClose={() => setDialog(undefined)}
        />
      )}
      {categories.data && types.data && typeof dialog === "object" && (
        <ServiceDialog
          service={dialog.service}
          categories={categories.data}
          types={types.data}
          onManageCategories={() => setDialog("categories")}
          onClose={() => setDialog(undefined)}
        />
      )}
    </>
  );
}
