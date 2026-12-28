"use client";

import {
  linkClientAccount,
  listClientAccountMatches,
  rejectClientAccountMatch,
  type ClientAccountMatch,
} from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import { useState } from "react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { toProblem } from "@/lib/problem";

/** Contas criadas no aplicativo que parecem ser de quem já tinha cadastro. */
export function AccountMatches() {
  const queryClient = useQueryClient();
  const [linking, setLinking] = useState<ClientAccountMatch>();
  const matches = useQuery({
    queryKey: ["clients", "account-matches"],
    queryFn: async () => (await listClientAccountMatches({ throwOnError: true })).data,
    staleTime: 0,
  });
  const review = useMutation({
    mutationFn: async ({ match, same }: { match: ClientAccountMatch; same: boolean }) => {
      const request = {
        path: { accountId: match.accountId },
        body: { clientId: match.client.id },
        throwOnError: true as const,
      };
      if (same) await linkClientAccount(request);
      else await rejectClientAccountMatch(request);
    },
    onSuccess: (_, { same }) => {
      toast.success(same ? "Conta ligada ao cadastro" : "Os cadastros continuam separados");
      setLinking(undefined);
    },
    onError: (error) => toast.error(toProblem(error).detail),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["clients"] }),
  });

  // Sem resposta, a lista de clientes continua útil. A consulta se repete na próxima visita.
  if (!matches.data?.length) return null;

  return (
    <section aria-labelledby="contas" className="mb-6 rounded-lg border bg-card p-6">
      <h2 id="contas" className="font-semibold">
        Contas do aplicativo para conferir
      </h2>
      <p className="mt-1 text-sm text-muted-foreground">
        Estas pessoas criaram conta com um telefone ou e-mail que já estava em outro cadastro.
      </p>
      <ul className="mt-4 divide-y">
        {matches.data.map((match) => (
          <li
            key={`${match.accountId}-${match.client.id}`}
            className="flex flex-wrap items-center justify-between gap-3 py-3 last:pb-0"
          >
            <div className="min-w-0 text-sm">
              <p className="break-words">
                Conta de <ClientLink client={match.account} />, cadastro de <ClientLink client={match.client} />
              </p>
              <p className="text-muted-foreground">{sameContact(match)}</p>
            </div>
            <div className="flex flex-wrap gap-2">
              <Button
                variant="outline"
                size="sm"
                disabled={review.isPending}
                onClick={() => review.mutate({ match, same: false })}
              >
                Não é a mesma pessoa
              </Button>
              <Button size="sm" disabled={review.isPending} onClick={() => setLinking(match)}>
                Ligar ao cadastro
              </Button>
            </div>
          </li>
        ))}
      </ul>
      {linking && (
        <Dialog open onOpenChange={(open) => !open && setLinking(undefined)}>
          <DialogContent>
            <DialogHeader>
              <DialogTitle>Ligar a conta a {linking.client.name}?</DialogTitle>
              <DialogDescription>
                Quem usa a conta de {linking.account.name} vai ver os horários, pacotes e pagamentos deste cadastro.
                Confirme antes com o cliente, por telefone ou pessoalmente.
              </DialogDescription>
            </DialogHeader>
            <DialogFooter>
              <Button variant="outline" onClick={() => setLinking(undefined)}>
                Voltar
              </Button>
              <Button disabled={review.isPending} onClick={() => review.mutate({ match: linking, same: true })}>
                Ligar ao cadastro
              </Button>
            </DialogFooter>
          </DialogContent>
        </Dialog>
      )}
    </section>
  );
}

function ClientLink({ client }: { client: ClientAccountMatch["client"] }) {
  return (
    <Link
      href={`/clientes/${client.id}`}
      className="rounded-sm font-medium underline-offset-4 outline-none hover:underline focus-visible:ring-[3px] focus-visible:ring-ring/50"
    >
      {client.name}
    </Link>
  );
}

function sameContact({ sameEmail, samePhone }: ClientAccountMatch) {
  if (sameEmail && samePhone) return "Mesmo telefone e e-mail";
  return sameEmail ? "Mesmo e-mail" : "Mesmo telefone";
}
