"use client";

import { getClientAccount, unlinkClientAccount } from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import { toast } from "sonner";
import { LoadError } from "@/components/page";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { formatDay } from "@/lib/format";
import { toProblem } from "@/lib/problem";

export function ClientAccount({ clientId, editable }: { clientId: string; editable: boolean }) {
  const queryClient = useQueryClient();
  const account = useQuery({
    queryKey: ["clients", clientId, "account"],
    queryFn: async () => (await getClientAccount({ path: { id: clientId }, throwOnError: true })).data,
  });
  const unlink = useMutation({
    mutationFn: (accountId: string) => unlinkClientAccount({ path: { accountId, clientId }, throwOnError: true }),
    onSuccess: () => toast.success("Cadastro desligado da conta"),
    onError: (error) => toast.error(toProblem(error).detail),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["clients"] }),
  });
  const own = account.data?.records.find((record) => record.clientId === clientId);
  const others = account.data?.records.filter((record) => record.clientId !== clientId) ?? [];

  return (
    <section aria-labelledby="conta" className="rounded-lg border bg-card p-6 lg:col-span-2">
      <h2 id="conta" className="mb-4 font-semibold">
        Conta no aplicativo
      </h2>
      {account.isError ? (
        <LoadError error={account.error} onRetry={() => account.refetch()} />
      ) : !account.data ? (
        <Skeleton className="h-6 w-64" />
      ) : !own ? (
        <p className="text-muted-foreground">Este cliente não usa o aplicativo.</p>
      ) : (
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <p>
              {own.removable ? "Ligado à conta" : "Conta criada"} em {formatDay(own.linkedAt)}
            </p>
            {others.map((record) => (
              <p key={record.clientId} className="text-sm text-muted-foreground">
                A mesma conta vê o cadastro de{" "}
                <Link
                  href={`/clientes/${record.clientId}`}
                  className="rounded-sm underline underline-offset-4 outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50"
                >
                  {record.clientName}
                </Link>
                {record.main && ", onde entram os próximos agendamentos"}
              </p>
            ))}
          </div>
          {editable && own.removable && account.data.accountId && (
            <Button
              variant="outline"
              size="sm"
              disabled={unlink.isPending}
              onClick={() => unlink.mutate(account.data.accountId!)}
            >
              Desligar da conta
            </Button>
          )}
        </div>
      )}
    </section>
  );
}
