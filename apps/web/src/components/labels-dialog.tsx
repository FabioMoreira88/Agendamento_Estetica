"use client";

import type { CatalogLabel, CreateCatalogLabelRequest, UpdateCatalogLabelRequest } from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useRef, useState } from "react";
import { FormError, text, TextField } from "@/components/form";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";

type LabelsDialogProps = {
  title: string;
  description: string;
  newLabel: string;
  labels: CatalogLabel[];
  /** Consultas que mostram estes nomes e precisam ser refeitas. */
  queryKeys: string[];
  create: (body: CreateCatalogLabelRequest) => Promise<unknown>;
  update: (id: string, body: UpdateCatalogLabelRequest) => Promise<unknown>;
  onClose: () => void;
};

/** Cadastro rápido das classificações do catálogo, que só têm nome. */
export function LabelsDialog({
  title,
  description,
  newLabel,
  labels,
  queryKeys,
  create,
  update,
  onClose,
}: LabelsDialogProps) {
  const queryClient = useQueryClient();
  const createForm = useRef<HTMLFormElement>(null);
  const [editing, setEditing] = useState<string>();
  const refresh = () => Promise.all(queryKeys.map((key) => queryClient.invalidateQueries({ queryKey: [key] })));
  const creation = useMutation({
    mutationFn: create,
    onSuccess: () => createForm.current?.reset(),
    onSettled: refresh,
  });
  const edition = useMutation({
    mutationFn: ({ label, ...change }: { label: CatalogLabel; name?: string; active?: boolean }) =>
      update(label.id, { version: label.version, ...change }),
    onSuccess: () => setEditing(undefined),
    onSettled: refresh,
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>{title}</DialogTitle>
          <DialogDescription>{description}</DialogDescription>
        </DialogHeader>
        <form
          ref={createForm}
          method="post"
          className="flex items-end gap-2"
          onSubmit={(event) => {
            event.preventDefault();
            edition.reset();
            creation.mutate({ name: text(new FormData(event.currentTarget), "name") });
          }}
        >
          <TextField className="grow" label={newLabel} name="name" maxLength={80} required />
          <Button type="submit" disabled={creation.isPending}>
            Adicionar
          </Button>
        </form>
        <FormError error={creation.error ?? edition.error} />
        {labels.length > 0 && (
          <ul className="divide-y rounded-lg border">
            {labels.map((label) => (
              <li key={label.id} className="p-2 pl-3">
                {editing === label.id ? (
                  <form
                    method="post"
                    className="flex gap-2"
                    onSubmit={(event) => {
                      event.preventDefault();
                      creation.reset();
                      edition.mutate({ label, name: text(new FormData(event.currentTarget), "name") });
                    }}
                  >
                    <Input
                      name="name"
                      aria-label={`Novo nome de ${label.name}`}
                      defaultValue={label.name}
                      maxLength={80}
                      required
                      autoFocus
                    />
                    <Button type="submit" size="sm" className="h-9" disabled={edition.isPending}>
                      Salvar
                    </Button>
                    <Button
                      type="button"
                      variant="ghost"
                      size="sm"
                      className="h-9"
                      onClick={() => {
                        edition.reset();
                        setEditing(undefined);
                      }}
                    >
                      Cancelar
                    </Button>
                  </form>
                ) : (
                  <div className="flex items-center gap-1">
                    <span className="grow">
                      {label.name}
                      {!label.active && (
                        <Badge variant="outline" className="ml-2">
                          Desativado
                        </Badge>
                      )}
                    </span>
                    <Button
                      variant="ghost"
                      size="sm"
                      aria-label={`Renomear ${label.name}`}
                      onClick={() => setEditing(label.id)}
                    >
                      Renomear
                    </Button>
                    <Button
                      variant="ghost"
                      size="sm"
                      aria-label={`${label.active ? "Desativar" : "Reativar"} ${label.name}`}
                      disabled={edition.isPending}
                      onClick={() => {
                        creation.reset();
                        edition.mutate({ label, active: !label.active });
                      }}
                    >
                      {label.active ? "Desativar" : "Reativar"}
                    </Button>
                  </div>
                )}
              </li>
            ))}
          </ul>
        )}
      </DialogContent>
    </Dialog>
  );
}
