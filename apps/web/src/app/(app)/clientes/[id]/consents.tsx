"use client";

import {
  grantConsent,
  listConsents,
  listConsentTerms,
  revokeConsent,
  type Consent,
  type ConsentTerm,
} from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { toast } from "sonner";
import { FormError } from "@/components/form";
import { LoadError } from "@/components/page";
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
import { formatDay } from "@/lib/format";
import { CONSENT_LABELS, CONSENT_TYPES } from "@/lib/labels";
import { toProblem } from "@/lib/problem";

export function Consents({ clientId, editable }: { clientId: string; editable: boolean }) {
  const queryClient = useQueryClient();
  const [reading, setReading] = useState<ConsentTerm>();
  const [revoking, setRevoking] = useState<Consent>();
  const key = ["consents", clientId];
  const terms = useQuery({
    queryKey: ["consent-terms"],
    queryFn: async () => (await listConsentTerms({ throwOnError: true })).data,
  });
  const consents = useQuery({
    queryKey: key,
    queryFn: async () => (await listConsents({ path: { id: clientId }, throwOnError: true })).data,
  });
  const revoke = useMutation({
    mutationFn: (consent: Consent) =>
      revokeConsent({ path: { id: clientId, consentId: consent.id }, throwOnError: true }),
    onSuccess: () => toast.success("Retirada registrada"),
    onError: (error) => toast.error(toProblem(error).detail),
    onSettled: () => queryClient.invalidateQueries({ queryKey: key }),
  });

  const failed = terms.isError ? terms : consents.isError ? consents : undefined;
  if (failed) return <LoadError error={failed.error} onRetry={() => failed.refetch()} />;
  if (!terms.data || !consents.data) return <Skeleton className="h-64 w-full" />;

  return (
    <section aria-labelledby="consentimentos" className="rounded-lg border bg-card p-6">
      <h2 id="consentimentos" className="font-semibold">
        Consentimentos
      </h2>
      <ul className="divide-y">
        {CONSENT_TYPES.map((type) => {
          const term = terms.data.find((item) => item.type === type);
          const history = consents.data.filter((item) => item.type === type);
          const active = history.find((item) => !item.revokedAt);
          const outdated = active && term && active.termVersion < term.version;
          return (
            <li key={type} className="flex flex-col gap-2 py-4 last:pb-0">
              <div>
                <h3 className="text-sm font-medium">{CONSENT_LABELS[type]}</h3>
                <p className={active ? "text-sm text-success" : "text-sm text-muted-foreground"}>
                  {active
                    ? `Aceito em ${formatDay(active.grantedAt)}, versão ${active.termVersion}`
                    : term
                      ? "Sem consentimento"
                      : "O texto deste termo ainda não foi publicado"}
                </p>
                {outdated && <p className="text-sm text-warning">Há uma versão mais nova do termo.</p>}
                {history
                  .filter((item) => item.revokedAt)
                  .map((item) => (
                    <p key={item.id} className="text-xs text-muted-foreground">
                      Versão {item.termVersion}: de {formatDay(item.grantedAt)} a {formatDay(item.revokedAt!)}
                    </p>
                  ))}
              </div>
              {editable && (active || term) && (
                <div className="flex gap-2">
                  {term && (!active || outdated) && (
                    <Button
                      variant="outline"
                      size="sm"
                      aria-label={`Ler e registrar: ${CONSENT_LABELS[type]}`}
                      onClick={() => setReading(term)}
                    >
                      Ler e registrar
                    </Button>
                  )}
                  {active && (
                    <Button
                      variant="ghost"
                      size="sm"
                      aria-label={`Retirar: ${CONSENT_LABELS[type]}`}
                      onClick={() => setRevoking(active)}
                    >
                      Retirar
                    </Button>
                  )}
                </div>
              )}
            </li>
          );
        })}
      </ul>
      {reading && (
        <GrantDialog
          clientId={clientId}
          term={reading}
          onClose={() => setReading(undefined)}
          onGranted={() => queryClient.invalidateQueries({ queryKey: key })}
        />
      )}
      <AlertDialog open={!!revoking} onOpenChange={(open) => !open && setRevoking(undefined)}>
        {revoking && (
          <AlertDialogContent>
            <AlertDialogHeader>
              <AlertDialogTitle>Registrar a retirada do consentimento?</AlertDialogTitle>
              <AlertDialogDescription>
                {CONSENT_LABELS[revoking.type]} deixa de valer hoje. O período em que valeu continua no histórico.
              </AlertDialogDescription>
            </AlertDialogHeader>
            <AlertDialogFooter>
              <AlertDialogCancel>Cancelar</AlertDialogCancel>
              <AlertDialogAction onClick={() => revoke.mutate(revoking)}>Registrar retirada</AlertDialogAction>
            </AlertDialogFooter>
          </AlertDialogContent>
        )}
      </AlertDialog>
    </section>
  );
}

function GrantDialog({
  clientId,
  term,
  onClose,
  onGranted,
}: {
  clientId: string;
  term: ConsentTerm;
  onClose: () => void;
  onGranted: () => void;
}) {
  const mutation = useMutation({
    mutationFn: () => grantConsent({ path: { id: clientId }, body: { termId: term.id }, throwOnError: true }),
    onSuccess: () => {
      toast.success("Consentimento registrado");
      onGranted();
      onClose();
    },
  });
  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="sm:max-w-xl">
        <DialogHeader>
          <DialogTitle>{CONSENT_LABELS[term.type]}</DialogTitle>
          <DialogDescription>
            Versão {term.version}, de {formatDay(term.publishedAt)}. Mostre o texto ao cliente antes de registrar.
          </DialogDescription>
        </DialogHeader>
        <FormError error={mutation.error} />
        <div
          tabIndex={0}
          role="region"
          aria-label="Texto do termo"
          className="max-h-[50dvh] overflow-y-auto rounded-md border bg-muted p-4 text-sm whitespace-pre-line"
        >
          {term.body}
        </div>
        <DialogFooter>
          <Button variant="outline" onClick={onClose}>
            Cancelar
          </Button>
          <Button onClick={() => mutation.mutate()} disabled={mutation.isPending}>
            O cliente aceitou
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
