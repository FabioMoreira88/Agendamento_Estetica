"use client";

import { listWhatsAppTexts, submitWhatsAppTexts, type WhatsAppText } from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { FormError } from "@/components/form";
import { LoadError } from "@/components/page";
import { Badge } from "@/components/ui/badge";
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

const STATUSES: Record<WhatsAppText["status"], { label: string; variant: "outline" | "secondary" | "destructive" }> = {
  NOT_SENT: { label: "Não enviado", variant: "outline" },
  IN_REVIEW: { label: "Em análise", variant: "outline" },
  APPROVED: { label: "Aprovado", variant: "secondary" },
  REJECTED: { label: "Recusado", variant: "destructive" },
  PAUSED: { label: "Pausado", variant: "destructive" },
};

const QUERY_KEY = ["whatsapp-texts"];

export function WhatsAppTextsDialog({ onClose }: { onClose: () => void }) {
  const queryClient = useQueryClient();
  const texts = useQuery({
    queryKey: QUERY_KEY,
    queryFn: async () => (await listWhatsAppTexts({ throwOnError: true })).data,
    staleTime: 0,
    retry: false,
  });
  const submit = useMutation({
    mutationFn: async () => (await submitWhatsAppTexts({ throwOnError: true })).data,
    onSuccess: (data) => {
      queryClient.setQueryData(QUERY_KEY, data);
      toast.success("Textos enviados para aprovação");
    },
    // Parte dos textos pode ter ido antes da falha.
    onError: () => queryClient.invalidateQueries({ queryKey: QUERY_KEY }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] grid-cols-1 overflow-y-auto sm:max-w-2xl">
        <DialogHeader>
          <DialogTitle>Textos do WhatsApp</DialogTitle>
          <DialogDescription>
            A Meta precisa aprovar cada texto antes do primeiro envio. Até lá, o aviso sai por e-mail,
            se esse envio estiver ligado.
          </DialogDescription>
        </DialogHeader>
        {texts.isError ? (
          <LoadError error={texts.error} onRetry={() => texts.refetch()} />
        ) : !texts.data ? (
          <Skeleton className="h-64 w-full" />
        ) : (
          <ul className="divide-y">
            {texts.data.map((text) => (
              <li key={text.title} className="flex flex-wrap items-start justify-between gap-x-4 gap-y-1 py-3">
                <div className="min-w-0 flex-1 basis-64">
                  <p className="font-medium">{text.title}</p>
                  <p className="text-sm text-muted-foreground">{text.example}</p>
                  {text.marketing && (
                    <p className="mt-1 text-sm text-warning">
                      A Meta tratou este texto como divulgação, que custa mais. Dá para pedir a revisão na conta da Meta.
                    </p>
                  )}
                </div>
                <Badge variant={STATUSES[text.status].variant}>{STATUSES[text.status].label}</Badge>
              </li>
            ))}
          </ul>
        )}
        <FormError error={submit.error} />
        <DialogFooter>
          <Button variant="outline" onClick={onClose}>
            Fechar
          </Button>
          {texts.data?.some((text) => text.status === "NOT_SENT") && (
            <Button disabled={submit.isPending} onClick={() => submit.mutate()}>
              Enviar para aprovação
            </Button>
          )}
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
