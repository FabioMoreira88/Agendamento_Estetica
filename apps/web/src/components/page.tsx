"use client";

import { useSession } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import { can, type PermissionCode } from "@/lib/access";
import { toProblem } from "@/lib/problem";

export function PageHeader({
  title,
  description,
  children,
}: {
  title: string;
  description?: string;
  children?: React.ReactNode;
}) {
  return (
    <div className="mb-6 flex flex-wrap items-end justify-between gap-x-6 gap-y-3">
      <title>{`${title} · Agendamento Estética`}</title>
      <div>
        <h1 className="text-2xl font-semibold">{title}</h1>
        {description && <p className="mt-1 max-w-prose text-sm text-muted-foreground">{description}</p>}
      </div>
      {children}
    </div>
  );
}

/** Evita mostrar uma tela que a API recusaria. */
export function RequirePermission({
  permission,
  children,
}: {
  permission: PermissionCode | PermissionCode[];
  children: React.ReactNode;
}) {
  const { profile } = useSession();
  if (can(profile, permission)) return children;
  return (
    <PageHeader title="Sem acesso" description="Seu perfil não permite abrir esta página. Fale com um administrador." />
  );
}

export function LoadError({ error, onRetry }: { error: unknown; onRetry: () => void }) {
  return (
    <div role="alert" className="flex flex-col items-start gap-3 rounded-lg border bg-card p-6">
      <p>{toProblem(error).detail}</p>
      <Button variant="outline" size="sm" onClick={onRetry}>
        Tentar novamente
      </Button>
    </div>
  );
}

export function Pagination({
  page,
  totalPages,
  totalItems,
  onChange,
}: {
  page: number;
  totalPages: number;
  totalItems: number;
  onChange: (page: number) => void;
}) {
  return (
    <nav aria-label="Páginas" className="mt-4 flex items-center justify-between gap-4 text-sm text-muted-foreground">
      <p className="tabular-nums">
        {totalItems === 1 ? "1 resultado" : `${totalItems.toLocaleString("pt-BR")} resultados`}
        {totalPages > 1 && `, página ${page + 1} de ${totalPages}`}
      </p>
      {totalPages > 1 && (
        <div className="flex gap-2">
          <Button variant="outline" size="sm" disabled={page === 0} onClick={() => onChange(page - 1)}>
            Anterior
          </Button>
          <Button variant="outline" size="sm" disabled={page + 1 >= totalPages} onClick={() => onChange(page + 1)}>
            Próxima
          </Button>
        </div>
      )}
    </nav>
  );
}
