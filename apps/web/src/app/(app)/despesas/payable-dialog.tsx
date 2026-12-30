"use client";

import {
  createPayable,
  listExpenseCategories,
  listSuppliers,
  updatePayable,
  type Payable,
} from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { toast } from "sonner";
import { FormError, SelectField, text, TextAreaField, TextField } from "@/components/form";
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
import { canInUnit } from "@/lib/access";
import { todayIn } from "@/lib/card";
import { MONEY_INPUT, parseMoney, toMoneyInput } from "@/lib/format";
import { everyPage } from "@/lib/pages";
import { monthsBetween, referenceMonthOptions, shiftMonth } from "@/lib/payable";

const NONE = "NONE";

/** A unidade e a repetição só são escolhidas na criação. */
export function PayableDialog({ payable, onClose }: { payable?: Payable; onClose: () => void }) {
  const { profile, unit } = useSession();
  const queryClient = useQueryClient();
  const units = profile.units.filter(({ id }) => canInUnit(profile, "payable:manage", id));
  const [dueOn, setDueOn] = useState(
    () => payable?.dueOn ?? todayIn((unit ?? units[0])?.timeZone ?? "America/Sao_Paulo"),
  );
  const savedDistance = payable ? monthsBetween(payable.dueOn, payable.referenceMonth) : 0;
  const choices = useQuery({
    queryKey: ["payables", "choices"],
    queryFn: async () => {
      const [suppliers, categories] = await Promise.all([
        everyPage((page) => listSuppliers({ query: { page, size: 100 }, throwOnError: true })),
        listExpenseCategories({ throwOnError: true }),
      ]);
      return { suppliers, categories: categories.data };
    },
  });
  /** O que foi desativado continua aparecendo na conta que já o usava. */
  const options = (items: { id: string; name: string; active: boolean }[], current: string | undefined) =>
    items.filter(({ id, active }) => active || id === current).map(({ id, name }) => ({ value: id, label: name }));

  const mutation = useMutation({
    mutationFn: async (form: FormData) => {
      const supplierId = text(form, "supplierId");
      const body = {
        categoryId: text(form, "categoryId"),
        supplierId: supplierId === NONE ? undefined : supplierId,
        description: text(form, "description"),
        notes: text(form, "notes") || undefined,
        amount: parseMoney(text(form, "amount")) ?? 0,
        dueOn,
        referenceMonth: shiftMonth(dueOn, Number(text(form, "referenceMonth"))),
      };
      if (payable) {
        await updatePayable({
          path: { id: payable.id },
          body: { ...body, version: payable.version },
          throwOnError: true,
        });
      } else {
        await createPayable({
          body: { ...body, unitId: text(form, "unitId"), months: Number(text(form, "months")) },
          throwOnError: true,
        });
      }
    },
    onSuccess: () => {
      toast.success(payable ? "Despesa salva" : "Despesa registrada");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["payables"] }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>{payable ? "Editar despesa" : "Nova despesa"}</DialogTitle>
          <DialogDescription>
            {payable && payable.months > 1
              ? "A mudança vale só para esta conta. As outras da repetição ficam como estão."
              : profile.commissionsEnabled
                ? "As comissões dos profissionais não entram aqui, porque têm a própria tela."
                : "Ela entra no fluxo de caixa e nos indicadores."}
          </DialogDescription>
        </DialogHeader>
        {choices.isError ? (
          <LoadError error={choices.error} onRetry={() => choices.refetch()} />
        ) : !choices.data ? (
          <Skeleton className="h-96 w-full" />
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
          <TextField
            label="Descrição"
            name="description"
            placeholder="Aluguel da loja"
            defaultValue={payable?.description}
            maxLength={120}
            required
            error={mutation.error}
          />
          <div className="grid items-start gap-4 sm:grid-cols-2">
            <SelectField
              label="Categoria"
              name="categoryId"
              placeholder="Escolha"
              defaultValue={payable?.category.id}
              required
              options={options(choices.data.categories, payable?.category.id)}
              error={mutation.error}
            />
            <SelectField
              label="Fornecedor"
              name="supplierId"
              defaultValue={payable?.supplier?.id ?? NONE}
              options={[{ value: NONE, label: "Nenhum" }, ...options(choices.data.suppliers, payable?.supplier?.id)]}
              error={mutation.error}
            />
            <TextField
              label="Valor em reais"
              name="amount"
              {...MONEY_INPUT}
              defaultValue={toMoneyInput(payable?.amount)}
              required
              error={mutation.error}
            />
            <TextField
              label="Vencimento"
              name="dueOn"
              type="date"
              value={dueOn}
              onChange={(event) => event.target.value && setDueOn(event.target.value)}
              required
              error={mutation.error}
            />
          </div>
          <SelectField
            label="Mês da despesa"
            name="referenceMonth"
            hint="Os indicadores contam a despesa neste mês, mesmo que ela vença em outro."
            defaultValue={String(savedDistance)}
            options={referenceMonthOptions(dueOn, savedDistance)}
            error={mutation.error}
          />
          {!payable && (
            <div className="grid items-start gap-4 sm:grid-cols-2">
              <SelectField
                label="Unidade"
                name="unitId"
                placeholder="Escolha"
                defaultValue={(unit ?? (units.length === 1 ? units[0] : undefined))?.id}
                required
                options={units.map(({ id, name }) => ({ value: id, label: name }))}
                error={mutation.error}
              />
              <TextField
                label="Quantos meses"
                name="months"
                type="number"
                min={1}
                max={60}
                defaultValue={1}
                hint="Cria uma conta por mês, cada uma com o valor inteiro."
                required
                error={mutation.error}
              />
            </div>
          )}
          <TextAreaField
            label="Observações"
            name="notes"
            defaultValue={payable?.notes}
            maxLength={500}
            error={mutation.error}
          />
          <FormError error={mutation.error} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Voltar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              Salvar despesa
            </Button>
          </DialogFooter>
        </form>
        )}
      </DialogContent>
    </Dialog>
  );
}
