"use client";

import { listUsers, updateUser, type User } from "@agendamento-estetica/api-client";
import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { MoreHorizontal, Plus } from "lucide-react";
import { useDeferredValue, useState } from "react";
import { toast } from "sonner";
import { LoadError, PageHeader, Pagination, RequirePermission } from "@/components/page";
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
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import { Input } from "@/components/ui/input";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { Skeleton } from "@/components/ui/skeleton";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { can } from "@/lib/access";
import { ROLE_CODES, ROLE_LABELS, type RoleCode } from "@/lib/labels";
import { toProblem } from "@/lib/problem";
import { AccessLinkDialog } from "./access-link-dialog";
import { UserDialog } from "./user-dialog";

const ANY = "todos";
type Status = "ativos" | "desativados" | typeof ANY;

type OpenDialog =
  | { kind: "create" }
  | { kind: "edit"; user: User }
  | { kind: "link"; user: User }
  | { kind: "deactivate"; user: User };

export default function UsersPage() {
  return (
    <RequirePermission permission="user:read">
      <Users />
    </RequirePermission>
  );
}

function Users() {
  const { profile, unit } = useSession();
  const queryClient = useQueryClient();
  const [search, setSearch] = useState("");
  const [role, setRole] = useState<RoleCode | typeof ANY>(ANY);
  const [status, setStatus] = useState<Status>("ativos");
  const [page, setPage] = useState(0);
  const [dialog, setDialog] = useState<OpenDialog>();

  const query = {
    search: useDeferredValue(search.trim()) || undefined,
    role: role === ANY ? undefined : role,
    active: status === ANY ? undefined : status === "ativos",
    unitId: unit?.id,
  };
  // Trocar de unidade volta para a primeira página, que pode ser a única.
  const [pageUnit, setPageUnit] = useState(unit?.id);
  if (pageUnit !== unit?.id) {
    setPageUnit(unit?.id);
    setPage(0);
  }

  const users = useQuery({
    queryKey: ["users", query, page],
    queryFn: async ({ signal }) =>
      (await listUsers({ query: { ...query, page, size: 20 }, signal, throwOnError: true })).data,
    placeholderData: keepPreviousData,
  });

  const setActive = useMutation({
    mutationFn: ({ user, active }: { user: User; active: boolean }) =>
      updateUser({ path: { id: user.id }, body: { version: user.version, active }, throwOnError: true }),
    onSuccess: (_, { user, active }) => toast.success(`Acesso de ${user.name} ${active ? "reativado" : "desativado"}`),
    onError: (error) => toast.error(toProblem(error).detail),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["users"] }),
  });

  return (
    <>
      <PageHeader
        title="Usuários"
        description={
          unit
            ? `Pessoas com perfil em ${unit.name}. Quem atua em todas as unidades aparece sem o filtro de unidade.`
            : undefined
        }
      >
        {can(profile, "user:manage") && (
          <Button onClick={() => setDialog({ kind: "create" })}>
            <Plus /> Convidar usuário
          </Button>
        )}
      </PageHeader>

      <div className="mb-4 flex flex-wrap gap-2">
        <Input
          type="search"
          aria-label="Buscar por nome ou e-mail"
          placeholder="Buscar por nome ou e-mail"
          className="bg-background sm:max-w-xs"
          maxLength={100}
          value={search}
          onChange={(event) => {
            setSearch(event.target.value);
            setPage(0);
          }}
        />
        <Select
          value={role}
          onValueChange={(value) => {
            setRole(value as RoleCode | typeof ANY);
            setPage(0);
          }}
        >
          <SelectTrigger aria-label="Perfil" className="bg-background">
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value={ANY}>Todos os perfis</SelectItem>
            {ROLE_CODES.map((code) => (
              <SelectItem key={code} value={code}>
                {ROLE_LABELS[code]}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
        <Select
          value={status}
          onValueChange={(value) => {
            setStatus(value as Status);
            setPage(0);
          }}
        >
          <SelectTrigger aria-label="Situação" className="bg-background">
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value="ativos">Ativos</SelectItem>
            <SelectItem value="desativados">Desativados</SelectItem>
            <SelectItem value={ANY}>Ativos e desativados</SelectItem>
          </SelectContent>
        </Select>
      </div>

      {users.isError ? (
        <LoadError error={users.error} onRetry={() => users.refetch()} />
      ) : !users.data ? (
        <Skeleton className="h-64 w-full" />
      ) : users.data.items.length === 0 ? (
        <p className="rounded-lg border bg-card p-6 text-muted-foreground">Nenhum usuário com estes filtros.</p>
      ) : (
        <>
          <div className="rounded-lg border bg-card" aria-busy={users.isPlaceholderData}>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead className="pl-4">Pessoa</TableHead>
                  <TableHead>Perfis</TableHead>
                  <TableHead>Situação</TableHead>
                  <TableHead className="pr-4">
                    <span className="sr-only">Ações</span>
                  </TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {users.data.items.map((user) => (
                  <TableRow key={user.id}>
                    <TableCell className="pl-4">
                      <span className="block font-medium">{user.name}</span>
                      <span className="block text-muted-foreground">{user.email}</span>
                    </TableCell>
                    <TableCell className="whitespace-normal">
                      <ul className="space-y-0.5">
                        {user.roles.map((item) => (
                          <li key={`${item.role}-${item.unitId}`}>
                            {ROLE_LABELS[item.role]}
                            <span className="text-muted-foreground"> · {item.unitName ?? "todas as unidades"}</span>
                          </li>
                        ))}
                      </ul>
                    </TableCell>
                    <TableCell>
                      <StatusBadge user={user} />
                    </TableCell>
                    <TableCell className="pr-4 text-right">
                      {user.editable && (
                        <DropdownMenu>
                          <DropdownMenuTrigger asChild>
                            <Button variant="ghost" size="icon-sm" aria-label={`Ações para ${user.name}`}>
                              <MoreHorizontal />
                            </Button>
                          </DropdownMenuTrigger>
                          <DropdownMenuContent align="end">
                            <DropdownMenuItem onSelect={() => setDialog({ kind: "edit", user })}>Editar</DropdownMenuItem>
                            {user.active && (
                              <DropdownMenuItem onSelect={() => setDialog({ kind: "link", user })}>
                                Gerar link de acesso
                              </DropdownMenuItem>
                            )}
                            <DropdownMenuSeparator />
                            {user.active ? (
                              <DropdownMenuItem
                                variant="destructive"
                                onSelect={() => setDialog({ kind: "deactivate", user })}
                              >
                                Desativar
                              </DropdownMenuItem>
                            ) : (
                              <DropdownMenuItem onSelect={() => setActive.mutate({ user, active: true })}>
                                Reativar
                              </DropdownMenuItem>
                            )}
                          </DropdownMenuContent>
                        </DropdownMenu>
                      )}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </div>
          <Pagination {...users.data} onChange={setPage} />
        </>
      )}

      {(dialog?.kind === "create" || dialog?.kind === "edit") && (
        <UserDialog
          user={dialog.kind === "edit" ? dialog.user : undefined}
          onClose={() => setDialog(undefined)}
          onCreated={(user) => setDialog({ kind: "link", user })}
        />
      )}
      {dialog?.kind === "link" && <AccessLinkDialog user={dialog.user} onClose={() => setDialog(undefined)} />}
      <AlertDialog open={dialog?.kind === "deactivate"} onOpenChange={(open) => !open && setDialog(undefined)}>
        {dialog?.kind === "deactivate" && (
          <AlertDialogContent>
            <AlertDialogHeader>
              <AlertDialogTitle>Desativar {dialog.user.name}?</AlertDialogTitle>
              <AlertDialogDescription>
                A pessoa sai do sistema na hora e não consegue mais entrar. O histórico continua guardado, e você pode
                reativar o cadastro depois.
              </AlertDialogDescription>
            </AlertDialogHeader>
            <AlertDialogFooter>
              <AlertDialogCancel>Cancelar</AlertDialogCancel>
              <AlertDialogAction onClick={() => setActive.mutate({ user: dialog.user, active: false })}>
                Desativar
              </AlertDialogAction>
            </AlertDialogFooter>
          </AlertDialogContent>
        )}
      </AlertDialog>
    </>
  );
}

function StatusBadge({ user }: { user: User }) {
  if (!user.active) return <Badge variant="outline">Desativado</Badge>;
  if (!user.passwordSet) {
    return (
      <Badge variant="outline" className="border-warning/40 text-warning">
        Convite pendente
      </Badge>
    );
  }
  return (
    <Badge variant="outline" className="border-success/40 text-success">
      Ativo
    </Badge>
  );
}
