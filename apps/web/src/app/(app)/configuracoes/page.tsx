"use client";

import { changeCompanySettings, summarizeCommissions } from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import { useState } from "react";
import { toast } from "sonner";
import { PageHeader, RequirePermission } from "@/components/page";
import { PROFILE_KEY, useSession } from "@/components/session-provider";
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
import { can } from "@/lib/access";
import { todayIn } from "@/lib/card";
import { formatMoney } from "@/lib/format";
import { toProblem } from "@/lib/problem";

export default function SettingsPage() {
  return (
    <RequirePermission permission="unit:manage">
      <PageHeader title="Configurações" description="Valem para todas as unidades do estabelecimento." />
      <Commissions />
    </RequirePermission>
  );
}

function Commissions() {
  const { profile } = useSession();
  const queryClient = useQueryClient();
  const [asking, setAsking] = useState(false);
  const enabled = profile.commissionsEnabled;
  const manages = can(profile, "commission:manage");
  const today = todayIn(profile.units[0]?.timeZone ?? "America/Sao_Paulo");
  const open = useQuery({
    queryKey: ["commissions", "summary", undefined, today],
    queryFn: async () => (await summarizeCommissions({ query: { until: today }, throwOnError: true })).data,
    enabled: manages,
  });
  const owed = open.data?.reduce((total, { payable }) => total + payable, 0) ?? 0;

  const change = useMutation({
    mutationFn: async (commissionsEnabled: boolean) =>
      (await changeCompanySettings({ body: { commissionsEnabled }, throwOnError: true })).data,
    onSuccess: ({ commissionsEnabled }) =>
      toast.success(commissionsEnabled ? "Comissão ligada" : "Comissão desligada"),
    onError: (error) => toast.error(toProblem(error).detail),
    onSettled: () =>
      Promise.all([
        queryClient.invalidateQueries({ queryKey: PROFILE_KEY }),
        queryClient.invalidateQueries({ queryKey: ["reports"] }),
      ]),
  });

  return (
    <section aria-labelledby="commissions-title" className="rounded-lg border bg-card p-4 sm:p-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div className="min-w-0 flex-1 basis-64">
          <h2 id="commissions-title" className="flex flex-wrap items-center gap-2 font-semibold">
            Comissão dos profissionais
            <Badge variant={enabled ? "default" : "outline"}>{enabled ? "Ligada" : "Desligada"}</Badge>
          </h2>
          <p className="mt-1 max-w-prose text-sm text-muted-foreground">
            {enabled
              ? "Cada serviço concluído gera uma comissão. Desligue se o estabelecimento não paga comissão."
              : "Os serviços concluídos não geram comissão, e o assunto não aparece nas telas nem no aplicativo."}
          </p>
          {!enabled && manages && (
            <p className="mt-3 text-sm">
              {owed > 0 && `Ainda há ${formatMoney(owed)} a pagar de antes. `}
              <Link href="/comissoes" className="underline underline-offset-4">
                Ver comissões antigas
              </Link>
            </p>
          )}
        </div>
        <Button
          variant={enabled ? "outline" : "default"}
          disabled={change.isPending}
          onClick={() => (enabled ? setAsking(true) : change.mutate(true))}
        >
          {enabled ? "Desligar comissão" : "Ligar comissão"}
        </Button>
      </div>
      <AlertDialog open={asking} onOpenChange={setAsking}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Desligar a comissão?</AlertDialogTitle>
            <AlertDialogDescription>
              Os próximos serviços concluídos não vão gerar comissão, mesmo que você ligue de novo depois. As regras e as
              comissões já geradas ficam guardadas.
              {owed > 0 && ` Há ${formatMoney(owed)} a pagar, que continuam disponíveis nesta página.`}
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>Voltar</AlertDialogCancel>
            <AlertDialogAction onClick={() => change.mutate(false)}>Desligar comissão</AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </section>
  );
}
