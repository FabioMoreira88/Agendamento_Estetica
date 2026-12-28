"use client";

import {
  createCommissionRule,
  listProfessionals,
  listServiceCategories,
  listServices,
  updateCommissionRule,
  type CommissionRule,
} from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { toast } from "sonner";
import { FormError, SelectField, text, TextField } from "@/components/form";
import { LoadError } from "@/components/page";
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
import { Skeleton } from "@/components/ui/skeleton";
import { canEverywhere, canInUnit } from "@/lib/access";
import { describeTarget } from "@/lib/commission";
import { MONEY_INPUT, parseMoney } from "@/lib/format";
import { COMMISSION_LABELS, type CommissionType } from "@/lib/labels";
import { everyPage } from "@/lib/pages";

const ANY = "ANY";

const KINDS = {
  PROFESSIONAL: "Um profissional",
  CATEGORY: "Uma categoria de serviços",
  CAMPAIGN: "Uma campanha, com datas",
};

type Kind = keyof typeof KINDS;

const toOptions = (items: { id: string; name: string }[]) => items.map(({ id, name }) => ({ value: id, label: name }));

/** A quem a regra se aplica só é escolhido na criação. */
export function RuleDialog({ rule, onClose }: { rule?: CommissionRule; onClose: () => void }) {
  const { profile, unit } = useSession();
  const queryClient = useQueryClient();
  const [kind, setKind] = useState<Kind>(rule?.campaign ? "CAMPAIGN" : "PROFESSIONAL");
  const [type, setType] = useState<CommissionType>(rule?.type ?? "PERCENT");
  const choices = useQuery({
    queryKey: ["commission-rule-choices"],
    queryFn: async () => {
      const [professionals, services, categories] = await Promise.all([
        everyPage((page) => listProfessionals({ query: { active: true, page, size: 100 }, throwOnError: true })),
        everyPage((page) => listServices({ query: { active: true, page, size: 100 }, throwOnError: true })),
        listServiceCategories({ throwOnError: true }),
      ]);
      return { professionals, services, categories: categories.data };
    },
    enabled: !rule,
  });
  const everywhere = canEverywhere(profile, "commission:manage");
  const units = profile.units.filter(({ id }) => canInUnit(profile, "commission:manage", id));

  const mutation = useMutation({
    mutationFn: async (form: FormData) => {
      const chosen = (name: string) => {
        const value = text(form, name);
        return value === ANY ? undefined : value || undefined;
      };
      const body = {
        type,
        value: parseMoney(text(form, "value")) ?? 0,
        campaign:
          kind === "CAMPAIGN"
            ? { name: text(form, "name"), startsOn: text(form, "startsOn"), endsOn: text(form, "endsOn") }
            : undefined,
      };
      if (rule) {
        await updateCommissionRule({
          path: { id: rule.id },
          body: { ...body, version: rule.version },
          throwOnError: true,
        });
      } else {
        await createCommissionRule({
          body: {
            ...body,
            unitId: chosen("unitId"),
            professionalId: chosen("professionalId"),
            serviceId: chosen("serviceId"),
            categoryId: chosen("categoryId"),
          },
          throwOnError: true,
        });
      }
    },
    onSuccess: () => {
      toast.success(rule ? "Regra salva" : "Regra criada");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["commissions"] }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>{rule ? "Editar regra" : "Nova regra de comissão"}</DialogTitle>
          <DialogDescription>
            {rule && `${describeTarget(rule)}. `}Vale para os próximos atendimentos concluídos. As comissões já geradas não
            mudam.
          </DialogDescription>
        </DialogHeader>
        {choices.isError ? (
          <LoadError error={choices.error} onRetry={() => choices.refetch()} />
        ) : !rule && !choices.data ? (
          <Skeleton className="h-80 w-full" />
        ) : (
        <form
          method="post"
          autoComplete="off"
          className="grid gap-4"
          onSubmit={(event) => {
            event.preventDefault();
            mutation.mutate(new FormData(event.currentTarget));
          }}
        >
          {choices.data && (
            <>
              <SelectField
                label="Regra para"
                name="kind"
                defaultValue={kind}
                onValueChange={(value) => setKind(value as Kind)}
                options={Object.entries(KINDS).map(([value, label]) => ({ value, label }))}
              />
              {kind !== "CATEGORY" && (
                <>
                  <SelectField
                    key={`professional-${kind}`}
                    label="Profissional"
                    name="professionalId"
                    placeholder="Escolha"
                    defaultValue={kind === "CAMPAIGN" ? ANY : undefined}
                    required
                    options={[
                      ...(kind === "CAMPAIGN" ? [{ value: ANY, label: "Todos" }] : []),
                      ...toOptions(choices.data.professionals),
                    ]}
                    error={mutation.error}
                  />
                  <SelectField
                    label="Serviço"
                    name="serviceId"
                    defaultValue={ANY}
                    options={[{ value: ANY, label: "Todos" }, ...toOptions(choices.data.services)]}
                    error={mutation.error}
                  />
                </>
              )}
              {kind !== "PROFESSIONAL" && (
                <SelectField
                  key={`category-${kind}`}
                  label="Categoria"
                  name="categoryId"
                  placeholder="Escolha"
                  defaultValue={kind === "CAMPAIGN" ? ANY : undefined}
                  required
                  options={[
                    ...(kind === "CAMPAIGN" ? [{ value: ANY, label: "Todas" }] : []),
                    ...toOptions(choices.data.categories),
                  ]}
                  error={mutation.error}
                />
              )}
              <SelectField
                label="Unidade"
                name="unitId"
                placeholder="Escolha"
                defaultValue={everywhere ? ANY : (unit ?? units[0])?.id}
                required
                options={[...(everywhere ? [{ value: ANY, label: "Todas" }] : []), ...toOptions(units)]}
                error={mutation.error}
              />
            </>
          )}
          {kind === "CAMPAIGN" && (
            <>
              <TextField
                label="Nome da campanha"
                name="name"
                defaultValue={rule?.campaign?.name}
                maxLength={120}
                required
                error={mutation.error}
              />
              <div className="grid gap-4 sm:grid-cols-2">
                <TextField
                  label="Primeiro dia"
                  name="startsOn"
                  type="date"
                  defaultValue={rule?.campaign?.startsOn}
                  required
                  error={mutation.error}
                />
                <TextField
                  label="Último dia"
                  name="endsOn"
                  type="date"
                  defaultValue={rule?.campaign?.endsOn}
                  required
                  error={mutation.error}
                />
              </div>
            </>
          )}
          <div className="grid items-start gap-4 sm:grid-cols-2">
            <SelectField
              label="Tipo de comissão"
              name="type"
              defaultValue={type}
              onValueChange={(value) => setType(value as CommissionType)}
              options={Object.entries(COMMISSION_LABELS).map(([value, label]) => ({ value, label }))}
            />
            <TextField
              label={type === "PERCENT" ? "Comissão em %" : "Comissão em reais"}
              name="value"
              {...MONEY_INPUT}
              title={type === "PERCENT" ? "Exemplo: 40" : MONEY_INPUT.title}
              hint="Zero quando não há comissão."
              defaultValue={rule?.value.toLocaleString("pt-BR")}
              required
              error={mutation.error}
            />
          </div>
          <FormError error={mutation.error} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Voltar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              Salvar regra
            </Button>
          </DialogFooter>
        </form>
        )}
      </DialogContent>
    </Dialog>
  );
}
