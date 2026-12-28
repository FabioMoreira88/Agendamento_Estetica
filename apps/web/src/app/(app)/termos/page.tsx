"use client";

import { listConsentTerms, publishConsentTerm, type ConsentTerm } from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { toast } from "sonner";
import { FormError, text, TextAreaField } from "@/components/form";
import { LoadError, PageHeader, RequirePermission } from "@/components/page";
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
import { CONSENT_LABELS, CONSENT_TYPES, type ConsentType } from "@/lib/labels";

export default function ConsentTermsPage() {
  return (
    <RequirePermission permission="consent-term:manage">
      <PageHeader
        title="Termos de consentimento"
        description="Use textos revisados por um advogado. Cada mudança cria uma nova versão, e o que o cliente já aceitou continua guardado."
      />
      <Terms />
    </RequirePermission>
  );
}

function Terms() {
  const [editing, setEditing] = useState<{ type: ConsentType; term?: ConsentTerm }>();
  const terms = useQuery({
    queryKey: ["consent-terms"],
    queryFn: async () => (await listConsentTerms({ throwOnError: true })).data,
  });
  if (terms.isError) return <LoadError error={terms.error} onRetry={() => terms.refetch()} />;
  if (!terms.data) return <Skeleton className="h-64 w-full" />;
  return (
    <>
      <ul className="divide-y rounded-lg border bg-card">
        {CONSENT_TYPES.map((type) => {
          const term = terms.data.find((item) => item.type === type);
          return (
            <li key={type} className="flex flex-wrap items-start justify-between gap-4 p-6">
              <div className="max-w-prose min-w-0 flex-1">
                <h2 className="font-semibold">{CONSENT_LABELS[type]}</h2>
                <p className="text-sm text-muted-foreground">
                  {term ? `Versão ${term.version}, de ${formatDay(term.publishedAt)}` : "Ainda não publicado"}
                </p>
                {term && <p className="mt-2 line-clamp-3 text-sm whitespace-pre-line">{term.body}</p>}
              </div>
              <Button
                variant="outline"
                aria-label={`${term ? "Nova versão" : "Publicar"}: ${CONSENT_LABELS[type]}`}
                onClick={() => setEditing({ type, term })}
              >
                {term ? "Nova versão" : "Publicar"}
              </Button>
            </li>
          );
        })}
      </ul>
      {editing && <TermDialog {...editing} onClose={() => setEditing(undefined)} />}
    </>
  );
}

function TermDialog({ type, term, onClose }: { type: ConsentType; term?: ConsentTerm; onClose: () => void }) {
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: (form: FormData) =>
      publishConsentTerm({ body: { type, body: text(form, "body") }, throwOnError: true }),
    onSuccess: async () => {
      toast.success("Termo publicado");
      await queryClient.invalidateQueries({ queryKey: ["consent-terms"] });
      onClose();
    },
  });
  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="sm:max-w-2xl">
        <DialogHeader>
          <DialogTitle>{CONSENT_LABELS[type]}</DialogTitle>
          <DialogDescription>
            {term
              ? "Os clientes que aceitaram a versão atual aparecem com aviso de versão mais nova."
              : "Depois de publicado, o texto não pode ser alterado, só substituído por outra versão."}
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
          <TextAreaField
            label="Texto do termo"
            name="body"
            defaultValue={term?.body}
            className="[&_textarea]:max-h-[50dvh] [&_textarea]:min-h-48"
            maxLength={20000}
            required
            error={mutation.error}
          />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Cancelar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              Publicar versão {(term?.version ?? 0) + 1}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
