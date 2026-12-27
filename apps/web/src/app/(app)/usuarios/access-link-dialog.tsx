"use client";

import { issueAccessLink, type User } from "@agendamento-estetica/api-client";
import { useMutation } from "@tanstack/react-query";
import { Check, Copy } from "lucide-react";
import { useState } from "react";
import { FormError } from "@/components/form";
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

export function AccessLinkDialog({ user, onClose }: { user: User; onClose: () => void }) {
  const [copied, setCopied] = useState(false);
  const mutation = useMutation({
    mutationFn: async () => (await issueAccessLink({ path: { id: user.id }, throwOnError: true })).data,
  });
  const link = mutation.data && `${window.location.origin}/definir-senha#${mutation.data.token}`;

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Link de acesso para {user.name}</DialogTitle>
          <DialogDescription>
            {link
              ? "Envie este link só para a pessoa. Ele funciona uma vez, vale 24 horas e não aparece de novo."
              : user.passwordSet
                ? "Com o link, a pessoa define uma nova senha. A senha atual continua valendo até lá."
                : "Com o link, a pessoa define a senha e passa a entrar no sistema."}{" "}
            {!link && "Links gerados antes deixam de funcionar."}
          </DialogDescription>
        </DialogHeader>
        <FormError error={mutation.error} />
        {link && (
          <div className="flex gap-2">
            <Input readOnly value={link} aria-label="Link de acesso" onFocus={(event) => event.target.select()} />
            <Button
              variant="outline"
              onClick={() =>
                navigator.clipboard.writeText(link).then(
                  () => setCopied(true),
                  () => setCopied(false),
                )
              }
            >
              {copied ? <Check /> : <Copy />}
              {copied ? "Copiado" : "Copiar"}
            </Button>
          </div>
        )}
        <DialogFooter>
          <Button variant={link ? "default" : "outline"} onClick={onClose}>
            {link ? "Concluir" : "Agora não"}
          </Button>
          {!link && (
            <Button onClick={() => mutation.mutate()} disabled={mutation.isPending}>
              Gerar link
            </Button>
          )}
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
