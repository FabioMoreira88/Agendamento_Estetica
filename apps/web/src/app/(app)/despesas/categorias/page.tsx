"use client";

import { listExpenseCategories, type ExpenseCategory } from "@agendamento-estetica/api-client";
import { useQuery } from "@tanstack/react-query";
import { Plus } from "lucide-react";
import { useState } from "react";
import { BackLink } from "@/components/back-link";
import { LoadError, PageHeader, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { canEverywhere } from "@/lib/access";
import { EXPENSE_KIND_LABELS } from "@/lib/labels";
import { CategoryDialog } from "./category-dialog";

export default function CategoriesPage() {
  return (
    <RequirePermission permission="payable:manage">
      <BackLink href="/despesas">Contas a pagar</BackLink>
      <Categories />
    </RequirePermission>
  );
}

function Categories() {
  const { profile } = useSession();
  const manages = canEverywhere(profile, "payable:manage");
  const [editing, setEditing] = useState<ExpenseCategory | "new">();
  const categories = useQuery({
    queryKey: ["payables", "categories"],
    queryFn: async () => (await listExpenseCategories({ throwOnError: true })).data,
  });

  return (
    <>
      <PageHeader
        title="Categorias de despesa"
        description={
          manages
            ? "Valem para todas as unidades."
            : "Valem para todas as unidades. Só quem gerencia todas elas pode mudar."
        }
      >
        {manages && (
          <Button onClick={() => setEditing("new")}>
            <Plus /> Nova categoria
          </Button>
        )}
      </PageHeader>
      {categories.isError ? (
        <LoadError error={categories.error} onRetry={() => categories.refetch()} />
      ) : !categories.data ? (
        <Skeleton className="h-64 w-full" />
      ) : (
        <ul className="divide-y rounded-lg border bg-card">
          {categories.data.map((category) => (
            <li key={category.id} className="flex flex-wrap items-center justify-between gap-x-6 gap-y-3 p-4">
              <div className="min-w-40 grow basis-0">
                <p className="flex flex-wrap items-center gap-2 font-medium break-words">
                  {category.name} {!category.active && <Badge variant="outline">Desativada</Badge>}
                </p>
                <p className="text-sm text-muted-foreground">{EXPENSE_KIND_LABELS[category.kind]}</p>
              </div>
              {manages && (
                <Button
                  variant="outline"
                  size="sm"
                  aria-label={`Editar ${category.name}`}
                  onClick={() => setEditing(category)}
                >
                  Editar
                </Button>
              )}
            </li>
          ))}
        </ul>
      )}
      {editing && (
        <CategoryDialog category={editing === "new" ? undefined : editing} onClose={() => setEditing(undefined)} />
      )}
    </>
  );
}
