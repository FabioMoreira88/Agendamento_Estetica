"use client";

import {
  createUser,
  listRoles,
  updateUser,
  updateUserRoles,
  type RoleInUnit,
  type User,
} from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Plus, Trash2 } from "lucide-react";
import { useState } from "react";
import { toast } from "sonner";
import { FormError, text, TextField } from "@/components/form";
import { useSession } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { hasEveryUnit } from "@/lib/access";
import { ROLE_LABELS, type RoleCode } from "@/lib/labels";

const EVERY_UNIT = "todas";

type RoleRow = { key: string; role: RoleCode | ""; unitId: string; unitName?: string };

function newRow(unitId = ""): RoleRow {
  return { key: crypto.randomUUID(), role: "", unitId };
}

function toRoles(rows: RoleRow[]): RoleInUnit[] {
  return rows
    .filter((row): row is RoleRow & { role: RoleCode } => row.role !== "")
    .map((row) => (row.unitId === EVERY_UNIT ? { role: row.role } : { role: row.role, unitId: row.unitId }));
}

function signature(roles: { role: RoleCode; unitId?: string }[]): string {
  return [...new Set(roles.map((item) => `${item.role}@${item.unitId ?? ""}`))].sort().join();
}

export function UserDialog({
  user,
  onClose,
  onCreated,
}: {
  user: User | undefined;
  onClose: () => void;
  onCreated: (user: User) => void;
}) {
  const { unit } = useSession();
  const queryClient = useQueryClient();
  // Guarda o que já foi salvo, para que uma nova tentativa parta da versão certa.
  const [saved, setSaved] = useState(user);
  const [rows, setRows] = useState<RoleRow[]>(() =>
    user
      ? user.roles.map((item) => ({
          key: crypto.randomUUID(),
          role: item.role,
          unitId: item.unitId ?? EVERY_UNIT,
          unitName: item.unitName,
        }))
      : [newRow(unit?.id)],
  );
  const complete = rows.length > 0 && rows.every((row) => row.role && row.unitId);

  const mutation = useMutation({
    mutationFn: async (form: FormData): Promise<User> => {
      const roles = toRoles(rows);
      const details = { name: text(form, "name"), email: text(form, "email"), phone: text(form, "phone") };
      if (!saved) {
        const { data } = await createUser({
          body: { ...details, phone: details.phone || undefined, roles },
          throwOnError: true,
        });
        return data;
      }
      const { data: updated } = await updateUser({
        path: { id: saved.id },
        body: { version: saved.version, ...details },
        throwOnError: true,
      });
      setSaved(updated);
      if (signature(updated.roles) === signature(roles)) return updated;
      const { data } = await updateUserRoles({
        path: { id: saved.id },
        body: { version: updated.version, roles },
        throwOnError: true,
      });
      return data;
    },
    onSuccess: (result) => {
      if (user) {
        toast.success("Alterações salvas");
        onClose();
      } else {
        onCreated(result);
      }
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["users"] }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto sm:max-w-xl">
        <DialogHeader>
          <DialogTitle>{user ? `Editar ${user.name}` : "Convidar usuário"}</DialogTitle>
          <DialogDescription>
            {user
              ? "As mudanças de perfil valem imediatamente."
              : "Depois de salvar, você gera um link para a pessoa definir a senha."}
          </DialogDescription>
        </DialogHeader>
        <form
          method="post"
          className="flex flex-col gap-4"
          onSubmit={(event) => {
            event.preventDefault();
            mutation.mutate(new FormData(event.currentTarget));
          }}
        >
          <FormError error={mutation.error} />
          <TextField
            label="Nome"
            name="name"
            defaultValue={user?.name}
            maxLength={120}
            autoComplete="off"
            required
            error={mutation.error}
          />
          <div className="grid gap-4 sm:grid-cols-2">
            <TextField
              label="E-mail"
              name="email"
              type="email"
              defaultValue={user?.email}
              maxLength={254}
              autoComplete="off"
              required
              error={mutation.error}
            />
            <TextField
              label="Telefone"
              name="phone"
              type="tel"
              defaultValue={user?.phone}
              maxLength={20}
              autoComplete="off"
              error={mutation.error}
            />
          </div>
          <RoleRows rows={rows} onChange={setRows} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Cancelar
            </Button>
            <Button type="submit" disabled={!complete || mutation.isPending}>
              {user ? "Salvar alterações" : "Salvar e gerar link"}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}

function RoleRows({ rows, onChange }: { rows: RoleRow[]; onChange: (rows: RoleRow[]) => void }) {
  const { profile } = useSession();
  const roles = useQuery({
    queryKey: ["roles"],
    queryFn: async () => (await listRoles({ throwOnError: true })).data,
  });
  const assignable = roles.data?.filter((role) => role.assignable) ?? [];
  const isCompanyWide = (code: string) => assignable.some((role) => role.code === code && role.companyWide);

  const update = (key: string, change: Partial<RoleRow>) =>
    onChange(
      rows.map((row) => {
        if (row.key !== key) return row;
        const next = { ...row, ...change };
        return isCompanyWide(next.role) ? { ...next, unitId: EVERY_UNIT } : next;
      }),
    );

  return (
    <fieldset className="flex flex-col gap-2">
      <legend className="mb-1.5 text-sm font-medium">Perfis</legend>
      {roles.isError && <FormError error={roles.error} />}
      {rows.map((row, index) => (
        <div key={row.key} className="grid grid-cols-[1fr_1fr_auto] gap-2">
          <Select value={row.role} onValueChange={(value) => update(row.key, { role: value as RoleCode })}>
            <SelectTrigger aria-label={`Perfil ${index + 1}`} className="w-full min-w-0">
              <SelectValue placeholder="Escolha o perfil" />
            </SelectTrigger>
            <SelectContent>
              {assignable.map((role) => (
                <SelectItem key={role.code} value={role.code}>
                  {ROLE_LABELS[role.code]}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
          <Select
            value={row.unitId}
            onValueChange={(value) => update(row.key, { unitId: value, unitName: undefined })}
            disabled={isCompanyWide(row.role)}
          >
            <SelectTrigger aria-label={`Unidade do perfil ${index + 1}`} className="w-full min-w-0">
              <SelectValue placeholder="Escolha a unidade" />
            </SelectTrigger>
            <SelectContent>
              {(hasEveryUnit(profile) || row.unitId === EVERY_UNIT) && (
                <SelectItem value={EVERY_UNIT}>Todas as unidades</SelectItem>
              )}
              {/* A lista da pessoa só traz unidades ativas, mas o perfil salvo pode ser de uma desativada. */}
              {row.unitName && !profile.units.some((unit) => unit.id === row.unitId) && (
                <SelectItem value={row.unitId}>{row.unitName}</SelectItem>
              )}
              {profile.units.map((unit) => (
                <SelectItem key={unit.id} value={unit.id}>
                  {unit.name}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
          <Button
            type="button"
            variant="ghost"
            size="icon"
            aria-label={`Remover perfil ${index + 1}`}
            disabled={rows.length === 1}
            onClick={() => onChange(rows.filter((other) => other.key !== row.key))}
          >
            <Trash2 />
          </Button>
        </div>
      ))}
      <Button
        type="button"
        variant="ghost"
        size="sm"
        className="self-start"
        onClick={() => onChange([...rows, newRow()])}
      >
        <Plus /> Adicionar perfil
      </Button>
    </fieldset>
  );
}
