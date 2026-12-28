"use client";

import {
  changeCardTerms,
  getCardTerms,
  type CardRate,
  type CardTerms,
  type UnitSummary,
} from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useId, useState } from "react";
import { toast } from "sonner";
import { FormError, SelectField, text } from "@/components/form";
import { LoadError } from "@/components/page";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { Skeleton } from "@/components/ui/skeleton";
import { MONEY_PATTERN, parseMoney } from "@/lib/format";

type Row = Pick<CardRate, "method" | "installments"> & { label: string; days: number };

const ROWS: Row[] = [
  { method: "DEBIT_CARD", installments: 1, label: "Débito", days: 1 },
  { method: "PAYMENT_LINK", installments: 1, label: "Link de pagamento", days: 30 },
  ...Array.from({ length: 12 }, (_, index) => ({
    method: "CREDIT_CARD" as const,
    installments: index + 1,
    label: index === 0 ? "Crédito à vista" : `Crédito em ${index + 1}x`,
    days: 30,
  })),
];

export function TermsDialog({
  units,
  defaultUnitId,
  onClose,
}: {
  units: Pick<UnitSummary, "id" | "name">[];
  defaultUnitId?: string;
  onClose: () => void;
}) {
  const id = useId();
  const [unitId, setUnitId] = useState(units.find((unit) => unit.id === defaultUnitId)?.id ?? units[0]?.id ?? "");
  const terms = useQuery({
    queryKey: ["card", "terms", unitId],
    queryFn: async () => (await getCardTerms({ path: { unitId }, throwOnError: true })).data,
    enabled: !!unitId,
  });
  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>Taxas e prazos</DialogTitle>
          <DialogDescription>
            Copie do contrato da maquininha. A mudança vale para as próximas vendas, e a taxa em branco fica como não
            cadastrada.
          </DialogDescription>
        </DialogHeader>
        {units.length > 1 && (
          <div>
            <Label htmlFor={id} className="mb-1.5">
              Unidade
            </Label>
            <Select value={unitId} onValueChange={setUnitId}>
              <SelectTrigger id={id} className="w-full">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                {units.map((unit) => (
                  <SelectItem key={unit.id} value={unit.id}>
                    {unit.name}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
          </div>
        )}
        {terms.isError ? (
          <LoadError error={terms.error} onRetry={() => terms.refetch()} />
        ) : !terms.data ? (
          <Skeleton className="h-64 w-full" />
        ) : (
          <TermsForm key={unitId} unitId={unitId} terms={terms.data} onClose={onClose} />
        )}
      </DialogContent>
    </Dialog>
  );
}

function TermsForm({ unitId, terms, onClose }: { unitId: string; terms: CardTerms; onClose: () => void }) {
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: (form: FormData) =>
      changeCardTerms({
        path: { unitId },
        body: {
          anticipated: text(form, "anticipated") === "true",
          rates: ROWS.flatMap(({ method, installments }) => {
            const percent = parseMoney(text(form, `percent-${method}-${installments}`));
            if (percent === undefined) return [];
            return [{ method, installments, percent, days: Number(text(form, `days-${method}-${installments}`)) }];
          }),
        },
        throwOnError: true,
      }),
    onSuccess: () => {
      toast.success("Taxas salvas");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["card", "terms"] }),
  });

  return (
    <form
      method="post"
      autoComplete="off"
      className="grid gap-4"
      onSubmit={(event) => {
        event.preventDefault();
        mutation.mutate(new FormData(event.currentTarget));
      }}
    >
      <SelectField
        label="Vendas parceladas"
        name="anticipated"
        defaultValue={String(terms.anticipated)}
        options={[
          { value: "false", label: "Cai uma parcela por mês" },
          { value: "true", label: "Cai tudo de uma vez" },
        ]}
        error={mutation.error}
      />
      <table className="w-full text-sm">
        <thead>
          <tr className="text-left">
            <th scope="col" className="pb-2 font-medium">
              Forma
            </th>
            <th scope="col" className="w-24 pb-2 font-medium">
              Taxa em %
            </th>
            <th scope="col" className="w-24 pb-2 pl-2 font-medium">
              Dias
            </th>
          </tr>
        </thead>
        <tbody>
          {ROWS.map(({ method, installments, label, days }) => {
            const rate = terms.rates.find(
              (candidate) => candidate.method === method && candidate.installments === installments,
            );
            return (
              <tr key={label}>
                <th scope="row" className="py-1 pr-2 text-left font-normal">
                  {label}
                </th>
                <td className="py-1">
                  <Input
                    name={`percent-${method}-${installments}`}
                    aria-label={`Taxa de ${label}, em %`}
                    inputMode="decimal"
                    pattern={MONEY_PATTERN}
                    title="Exemplo: 3,49"
                    maxLength={5}
                    defaultValue={rate?.percent.toLocaleString("pt-BR")}
                  />
                </td>
                <td className="py-1 pl-2">
                  <Input
                    name={`days-${method}-${installments}`}
                    aria-label={`Dias de ${label}`}
                    type="number"
                    min={0}
                    max={60}
                    required
                    defaultValue={rate?.days ?? days}
                  />
                </td>
              </tr>
            );
          })}
        </tbody>
      </table>
      <p className="text-xs text-muted-foreground">
        Dias da venda até o dinheiro cair. Nas vendas parceladas, até a primeira parcela.
      </p>
      <FormError error={mutation.error} />
      <DialogFooter>
        <Button type="button" variant="outline" onClick={onClose}>
          Voltar
        </Button>
        <Button type="submit" disabled={mutation.isPending}>
          Salvar
        </Button>
      </DialogFooter>
    </form>
  );
}
