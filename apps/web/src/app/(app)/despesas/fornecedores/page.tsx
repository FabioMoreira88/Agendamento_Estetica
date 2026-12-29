"use client";

import { listSuppliers, type Supplier } from "@agendamento-estetica/api-client";
import { maskDocument, maskPhone } from "@agendamento-estetica/masks";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { Plus } from "lucide-react";
import { useState } from "react";
import { BackLink } from "@/components/back-link";
import { LoadError, PageHeader, Pagination, RequirePermission } from "@/components/page";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Skeleton } from "@/components/ui/skeleton";
import { SupplierDialog } from "./supplier-dialog";

export default function SuppliersPage() {
  return (
    <RequirePermission permission="payable:manage">
      <BackLink href="/despesas">Contas a pagar</BackLink>
      <Suppliers />
    </RequirePermission>
  );
}

function Suppliers() {
  const [search, setSearch] = useState("");
  const [page, setPage] = useState(0);
  const [editing, setEditing] = useState<Supplier | "new">();
  const suppliers = useQuery({
    queryKey: ["payables", "suppliers", search, page],
    queryFn: async ({ signal }) =>
      (await listSuppliers({ query: { search: search || undefined, page, size: 20 }, signal, throwOnError: true }))
        .data,
    placeholderData: keepPreviousData,
  });

  return (
    <>
      <PageHeader title="Fornecedores" description="Para quem o estabelecimento paga. Valem para todas as unidades.">
        <Button onClick={() => setEditing("new")}>
          <Plus /> Novo fornecedor
        </Button>
      </PageHeader>
      <Input
        type="search"
        aria-label="Buscar por nome ou documento"
        placeholder="Buscar por nome ou documento"
        className="mb-4 max-w-sm bg-background"
        maxLength={100}
        value={search}
        onChange={(event) => {
          setSearch(event.target.value);
          setPage(0);
        }}
      />
      {suppliers.isError ? (
        <LoadError error={suppliers.error} onRetry={() => suppliers.refetch()} />
      ) : !suppliers.data ? (
        <Skeleton className="h-64 w-full" />
      ) : suppliers.data.items.length === 0 ? (
        <p className="rounded-lg border bg-card p-6 text-muted-foreground">
          {search ? "Nenhum fornecedor encontrado." : "Nenhum fornecedor cadastrado."}
        </p>
      ) : (
        <div aria-busy={suppliers.isPlaceholderData}>
          <ul className="divide-y rounded-lg border bg-card">
            {suppliers.data.items.map((supplier) => (
              <li key={supplier.id} className="flex flex-wrap items-center justify-between gap-x-6 gap-y-3 p-4">
                <div className="min-w-40 grow basis-0">
                  <p className="flex flex-wrap items-center gap-2 font-medium break-words">
                    {supplier.name} {!supplier.active && <Badge variant="outline">Desativado</Badge>}
                  </p>
                  <p className="text-sm break-words text-muted-foreground">
                    {[maskDocument(supplier.document ?? ""), maskPhone(supplier.phone ?? ""), supplier.email].filter(Boolean).join(" · ")}
                  </p>
                </div>
                <Button
                  variant="outline"
                  size="sm"
                  aria-label={`Editar ${supplier.name}`}
                  onClick={() => setEditing(supplier)}
                >
                  Editar
                </Button>
              </li>
            ))}
          </ul>
          <Pagination {...suppliers.data} onChange={setPage} />
        </div>
      )}
      {editing && (
        <SupplierDialog supplier={editing === "new" ? undefined : editing} onClose={() => setEditing(undefined)} />
      )}
    </>
  );
}
