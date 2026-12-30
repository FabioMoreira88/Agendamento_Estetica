"use client";

import {
  createProfessional,
  listServices,
  listUsers,
  updateProfessional,
  type Professional,
  type Service,
} from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import {
  CheckboxGroup,
  FormError,
  MaskedField,
  SelectField,
  text,
  TextField,
} from "@/components/form";
import { LoadError } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Skeleton } from "@/components/ui/skeleton";
import { can, canInUnit } from "@/lib/access";
import { BOND_LABELS, type Bond } from "@/lib/labels";
import { everyPage } from "@/lib/pages";

const NO_ACCOUNT = "NONE";
const DEACTIVATED = "Desativados";

type Option = { id: string; name: string };

/** As opções atuais do cadastro continuam na lista mesmo que tenham sido desativadas depois. */
function toOptions(available: Option[], current: Option[] = []) {
  const extra = current.filter(
    ({ id }) => !available.some((option) => option.id === id),
  );
  return [...available, ...extra].map(({ id, name }) => ({
    value: id,
    label: name,
  }));
}

function toServiceOptions(available: Service[], current?: Option[]) {
  const categories = new Map(
    available.map(({ id, category }) => [id, category.name]),
  );
  return toOptions(available, current)
    .map((option) => ({
      ...option,
      group: categories.get(option.value) ?? DEACTIVATED,
    }))
    .sort(
      (a, b) =>
        Number(a.group === DEACTIVATED) - Number(b.group === DEACTIVATED) ||
        a.group.localeCompare(b.group, "pt-BR"),
    );
}

export function ProfessionalDialog({
  professional,
  onClose,
  onSaved,
}: {
  professional?: Professional;
  onClose: () => void;
  onSaved: (professional: Professional) => void;
}) {
  const { profile, unit } = useSession();
  const queryClient = useQueryClient();
  const canSeeUsers = can(profile, "user:read");
  const choices = useQuery({
    queryKey: ["professional-choices", canSeeUsers],
    queryFn: async () => {
      const [services, users] = await Promise.all([
        everyPage((page) =>
          listServices({
            query: { active: true, page, size: 100 },
            throwOnError: true,
          }),
        ),
        canSeeUsers
          ? everyPage((page) =>
              listUsers({
                query: { active: true, page, size: 100 },
                throwOnError: true,
              }),
            )
          : [],
      ]);
      return {
        services,
        users: users.filter((user) =>
          user.roles.some(({ role }) => role !== "CLIENT"),
        ),
      };
    },
  });
  const units = profile.units.filter(({ id }) =>
    canInUnit(profile, "professional:manage", id),
  );
  const defaultUnit = unit ?? (units.length === 1 ? units[0] : undefined);

  const mutation = useMutation({
    mutationFn: async (form: FormData) => {
      const account = text(form, "userId");
      const userId = account === NO_ACCOUNT ? undefined : account || undefined;
      const body = {
        name: text(form, "name"),
        phone: text(form, "phone"),
        email: text(form, "email"),
        specialties: text(form, "specialties"),
        bond: text(form, "bond") as Bond,
        unitIds: form.getAll("unitIds").map(String),
        serviceIds: form.getAll("serviceIds").map(String),
      };
      if (professional) {
        const { data } = await updateProfessional({
          path: { id: professional.id },
          body: {
            ...body,
            account: canSeeUsers ? { userId } : undefined,
            version: professional.version,
          },
          throwOnError: true,
        });
        return data;
      }
      const { data } = await createProfessional({
        body: {
          ...body,
          phone: body.phone || undefined,
          email: body.email || undefined,
          userId,
        },
        throwOnError: true,
      });
      return data;
    },
    onSuccess: (saved) => {
      toast.success(
        professional ? "Profissional salvo" : "Profissional cadastrado",
      );
      onSaved(saved);
    },
    onSettled: () =>
      queryClient.invalidateQueries({ queryKey: ["professionals"] }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent
        className="max-h-[calc(100dvh-2rem)] overflow-y-auto sm:max-w-2xl"
        aria-describedby={undefined}
      >
        <DialogHeader>
          <DialogTitle>
            {professional ? `Editar ${professional.name}` : "Novo profissional"}
          </DialogTitle>
        </DialogHeader>
        {choices.isError ? (
          <LoadError error={choices.error} onRetry={() => choices.refetch()} />
        ) : !choices.data ? (
          <Skeleton className="h-80 w-full" />
        ) : (
          <form
            method="post"
            autoComplete="off"
            className="grid gap-4 sm:grid-cols-2"
            onSubmit={(event) => {
              event.preventDefault();
              mutation.mutate(new FormData(event.currentTarget));
            }}
          >
            <TextField
              label="Nome"
              name="name"
              defaultValue={professional?.name}
              maxLength={120}
              required
              error={mutation.error}
            />
            <TextField
              label="Especialidades"
              name="specialties"
              placeholder="Estética facial, depilação"
              defaultValue={professional?.specialties}
              maxLength={300}
              error={mutation.error}
            />
            <MaskedField
              label="Telefone"
              name="phone"
              format="phone"
              defaultValue={professional?.phone}
              error={mutation.error}
            />
            <TextField
              label="E-mail"
              name="email"
              type="email"
              defaultValue={professional?.email}
              maxLength={254}
              error={mutation.error}
            />
            <SelectField
              className="sm:col-span-2"
              label="Vínculo"
              name="bond"
              hint={
                profile.commissionsEnabled
                  ? "Decide quando a comissão é devida: para empregado, na conclusão do atendimento; para parceiro, conforme o cliente paga."
                  : undefined
              }
              placeholder="Escolha"
              defaultValue={professional?.bond}
              required
              options={Object.entries(BOND_LABELS).map(([value, label]) => ({
                value,
                label,
              }))}
              error={mutation.error}
            />
            <CheckboxGroup
              className="sm:col-span-2"
              label="Unidades em que atua"
              name="unitIds"
              options={toOptions(units, professional?.units)}
              selected={
                new Set(
                  professional
                    ? professional.units.map(({ id }) => id)
                    : defaultUnit && [defaultUnit.id],
                )
              }
              empty="Cadastre uma unidade antes."
              error={mutation.error}
            />
            <CheckboxGroup
              className="sm:col-span-2"
              label="Serviços que realiza"
              name="serviceIds"
              options={toServiceOptions(
                choices.data.services,
                professional?.services,
              )}
              selected={new Set(professional?.services.map(({ id }) => id))}
              empty="Nenhum serviço cadastrado ainda."
              error={mutation.error}
            />
            {canSeeUsers && (
              <SelectField
                className="sm:col-span-2"
                label="Acesso ao sistema"
                name="userId"
                hint="Liga este cadastro ao usuário com que a pessoa entra. Crie o usuário antes, em Usuários."
                defaultValue={professional?.user?.id ?? NO_ACCOUNT}
                options={[
                  { value: NO_ACCOUNT, label: "Não entra no sistema" },
                  ...toOptions(
                    choices.data.users.map(({ id, name, email }) => ({
                      id,
                      name: `${name} (${email})`,
                    })),
                    professional?.user && [professional.user],
                  ),
                ]}
                error={mutation.error}
              />
            )}
            {mutation.isError && (
              <div className="sm:col-span-2">
                <FormError error={mutation.error} />
              </div>
            )}
            <DialogFooter className="sm:col-span-2">
              <Button type="button" variant="outline" onClick={onClose}>
                Cancelar
              </Button>
              <Button type="submit" disabled={mutation.isPending}>
                {professional ? "Salvar alterações" : "Cadastrar profissional"}
              </Button>
            </DialogFooter>
          </form>
        )}
      </DialogContent>
    </Dialog>
  );
}
