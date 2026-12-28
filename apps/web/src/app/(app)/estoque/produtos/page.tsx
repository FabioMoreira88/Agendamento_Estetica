"use client";

import {
  createProductCategory,
  listProductCategories,
  listProducts,
  updateProductCategory,
  type Product,
} from "@agendamento-estetica/api-client";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { Plus } from "lucide-react";
import { useDeferredValue, useState } from "react";
import { BackLink } from "@/components/back-link";
import { LabelsDialog } from "@/components/labels-dialog";
import { LoadError, PageHeader, Pagination, RequirePermission } from "@/components/page";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Skeleton } from "@/components/ui/skeleton";
import { MEASURE_LABELS } from "@/lib/labels";
import { ProductDialog } from "./product-dialog";

export default function ProductsPage() {
  return (
    <RequirePermission permission="stock:manage">
      <BackLink href="/estoque">Estoque</BackLink>
      <Products />
    </RequirePermission>
  );
}

function Products() {
  const [search, setSearch] = useState("");
  const [page, setPage] = useState(0);
  const [dialog, setDialog] = useState<{ product?: Product } | "categories">();
  const term = useDeferredValue(search.trim()) || undefined;
  const categories = useQuery({
    queryKey: ["stock", "categories"],
    queryFn: async () => (await listProductCategories({ throwOnError: true })).data,
  });
  const products = useQuery({
    queryKey: ["stock", "products", term, page],
    queryFn: async ({ signal }) =>
      (await listProducts({ query: { search: term, page, size: 20 }, signal, throwOnError: true })).data,
    placeholderData: keepPreviousData,
  });
  const failed = [categories, products].find((result) => result.isError);

  return (
    <>
      <PageHeader
        title="Produtos"
        description="Valem em todas as unidades. O que cada serviço usa é definido em Serviços."
      >
        {categories.data && (
          <div className="flex flex-wrap gap-2">
            <Button variant="outline" onClick={() => setDialog("categories")}>
              Categorias
            </Button>
            <Button onClick={() => setDialog({})}>
              <Plus /> Novo produto
            </Button>
          </div>
        )}
      </PageHeader>
      <Input
        type="search"
        aria-label="Buscar produto"
        placeholder="Buscar produto"
        className="mb-4 max-w-sm bg-background"
        maxLength={100}
        value={search}
        onChange={(event) => {
          setSearch(event.target.value);
          setPage(0);
        }}
      />
      {failed ? (
        <LoadError error={failed.error} onRetry={() => failed.refetch()} />
      ) : !products.data || !categories.data ? (
        <Skeleton className="h-64 w-full" />
      ) : products.data.items.length === 0 ? (
        <p className="rounded-lg border bg-card p-6 text-muted-foreground">
          {search ? "Nenhum produto encontrado." : "Nenhum produto cadastrado."}
        </p>
      ) : (
        <div aria-busy={products.isPlaceholderData}>
          <ul className="divide-y rounded-lg border bg-card">
            {products.data.items.map((product) => (
              <li key={product.id} className="flex flex-wrap items-center justify-between gap-x-6 gap-y-3 p-4">
                <div className="min-w-40 grow basis-0">
                  <p className="flex flex-wrap items-center gap-2 font-medium break-words">
                    {product.name} {!product.active && <Badge variant="outline">Desativado</Badge>}
                  </p>
                  <p className="text-sm break-words text-muted-foreground">
                    {product.category.name}, {MEASURE_LABELS[product.measure].toLowerCase()}
                    {product.tracksLots && ", com validade"}
                  </p>
                </div>
                <Button
                  variant="outline"
                  size="sm"
                  aria-label={`Editar ${product.name}`}
                  onClick={() => setDialog({ product })}
                >
                  Editar
                </Button>
              </li>
            ))}
          </ul>
          <Pagination {...products.data} onChange={setPage} />
        </div>
      )}
      {categories.data && dialog === "categories" && (
        <LabelsDialog
          title="Categorias de produtos"
          description="Desativada, uma categoria não aparece em novos produtos."
          newLabel="Nova categoria"
          labels={categories.data}
          queryKeys={["stock"]}
          create={(body) => createProductCategory({ body, throwOnError: true })}
          update={(id, change) => {
            const { name, active } = categories.data.find((category) => category.id === id)!;
            return updateProductCategory({ path: { id }, body: { name, active, ...change }, throwOnError: true });
          }}
          onClose={() => setDialog(undefined)}
        />
      )}
      {categories.data && typeof dialog === "object" && (
        <ProductDialog
          product={dialog.product}
          categories={categories.data}
          onManageCategories={() => setDialog("categories")}
          onClose={() => setDialog(undefined)}
        />
      )}
    </>
  );
}
