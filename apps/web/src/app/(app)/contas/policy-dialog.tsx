"use client";

import { changeDepositPolicy, listDepositPolicies, type DepositPolicy } from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { FormError, text, TextField } from "@/components/form";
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
import { Skeleton } from "@/components/ui/skeleton";

export function PolicyDialog({ onClose }: { onClose: () => void }) {
  const policies = useQuery({
    queryKey: ["deposit-policies"],
    queryFn: async () => (await listDepositPolicies({ throwOnError: true })).data,
  });
  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>Regra do sinal</DialogTitle>
          <DialogDescription>
            Quem cancela com esta antecedência fica com o sinal como crédito ou recebe de volta. Depois disso, ou em caso
            de falta, o sinal é do estabelecimento. A mudança vale para os próximos sinais.
          </DialogDescription>
        </DialogHeader>
        {policies.isError ? (
          <LoadError error={policies.error} onRetry={() => policies.refetch()} />
        ) : !policies.data ? (
          <Skeleton className="h-24 w-full" />
        ) : (
          <PolicyForm policies={policies.data} onClose={onClose} />
        )}
      </DialogContent>
    </Dialog>
  );
}

function PolicyForm({ policies, onClose }: { policies: DepositPolicy[]; onClose: () => void }) {
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: async (form: FormData) => {
      for (const { unit, noticeHours } of policies) {
        const next = Number(text(form, unit.id));
        if (next !== noticeHours) {
          await changeDepositPolicy({ path: { unitId: unit.id }, body: { noticeHours: next }, throwOnError: true });
        }
      }
    },
    onSuccess: () => {
      toast.success("Regra salva");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["deposit-policies"] }),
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
      {policies.map(({ unit, noticeHours }) => (
        <TextField
          key={unit.id}
          label={`${unit.name}, em horas`}
          name={unit.id}
          type="number"
          min={0}
          max={720}
          defaultValue={noticeHours}
          required
        />
      ))}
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
