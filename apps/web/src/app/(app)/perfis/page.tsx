"use client";

import { listPermissions, listRoles, updateRolePermissions, type Role } from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { toast } from "sonner";
import { FormError } from "@/components/form";
import { LoadError, PageHeader, RequirePermission } from "@/components/page";
import { PROFILE_KEY } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { Skeleton } from "@/components/ui/skeleton";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";

type Draft = Partial<Record<Role["code"], string[]>>;

const sameSet = (a: string[], b: string[]) => a.length === b.length && a.every((item) => b.includes(item));

export default function RolesPage() {
  return (
    <RequirePermission permission="role:manage">
      <PageHeader
        title="Perfis e permissões"
        description="Uma permissão dada a um perfil restrito a uma unidade vale só naquela unidade. O Administrador é fixo."
      />
      <p className="mb-6 rounded-lg border border-warning/40 bg-card p-4">
        <strong className="font-medium">Cuidado com a coluna Cliente.</strong> Qualquer pessoa pode criar uma conta de
        cliente pelo aplicativo. O que você marcar vale para todos os clientes, atuais e novos, em todas as unidades.
        Eles usam essas funções entrando neste sistema, com o mesmo e-mail e a mesma senha do aplicativo.
      </p>
      <PermissionMatrix />
    </RequirePermission>
  );
}

function PermissionMatrix() {
  const queryClient = useQueryClient();
  const [draft, setDraft] = useState<Draft>({});
  const roles = useQuery({
    queryKey: ["roles"],
    queryFn: async () => (await listRoles({ throwOnError: true })).data,
  });
  const permissions = useQuery({
    queryKey: ["permissions"],
    queryFn: async () => (await listPermissions({ throwOnError: true })).data,
  });
  const changed = (roles.data ?? []).filter((role) => {
    const next = draft[role.code];
    return next && !sameSet(next, role.permissions);
  });

  const save = useMutation({
    mutationFn: async () => {
      for (const role of changed) {
        await updateRolePermissions({
          path: { code: role.code },
          body: { version: role.version, permissions: draft[role.code] ?? [] },
          throwOnError: true,
        });
      }
    },
    onSuccess: () => toast.success("Permissões salvas"),
    onSettled: async () => {
      await queryClient.invalidateQueries({ queryKey: ["roles"] });
      await queryClient.invalidateQueries({ queryKey: PROFILE_KEY });
      setDraft({});
    },
  });

  const failed = roles.isError ? roles : permissions.isError ? permissions : undefined;
  if (failed) return <LoadError error={failed.error} onRetry={() => failed.refetch()} />;
  if (!roles.data || !permissions.data) return <Skeleton className="h-64 w-full" />;

  const toggle = (role: Role, permission: string, checked: boolean) => {
    const current = draft[role.code] ?? role.permissions;
    setDraft({
      ...draft,
      [role.code]: checked ? [...current, permission] : current.filter((item) => item !== permission),
    });
  };

  return (
    <div className="flex flex-col gap-4">
      <FormError error={save.error} />
      <div className="rounded-lg border bg-card">
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead className="min-w-48 pl-4">Permissão</TableHead>
              {roles.data.map((role) => (
                <TableHead key={role.code} className="text-center">
                  {role.name}
                </TableHead>
              ))}
            </TableRow>
          </TableHeader>
          <TableBody>
            {permissions.data.map((permission) => (
              <TableRow key={permission.code}>
                <TableCell className="pl-4 font-medium whitespace-normal">{permission.description}</TableCell>
                {roles.data.map((role) => (
                  <TableCell key={role.code} className="text-center">
                    <Checkbox
                      aria-label={`${permission.description}: ${role.name}`}
                      checked={(draft[role.code] ?? role.permissions).includes(permission.code)}
                      disabled={!role.editable || permission.adminOnly || save.isPending}
                      onCheckedChange={(checked) => toggle(role, permission.code, checked === true)}
                    />
                  </TableCell>
                ))}
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </div>
      <div className="flex gap-2">
        <Button onClick={() => save.mutate()} disabled={changed.length === 0 || save.isPending}>
          Salvar permissões
        </Button>
        {changed.length > 0 && (
          <Button variant="ghost" onClick={() => setDraft({})} disabled={save.isPending}>
            Descartar mudanças
          </Button>
        )}
      </div>
    </div>
  );
}
