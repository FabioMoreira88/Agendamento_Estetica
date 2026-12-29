"use client";

import { getClient, listClients } from "@agendamento-estetica/api-client";
import { maskPhone } from "@agendamento-estetica/masks";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { useDeferredValue, useId, useState } from "react";
import { FormError } from "@/components/form";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";

/** Busca e escolhe um cliente ativo. */
export function ClientPicker({
  clientId,
  onChange,
  children,
}: {
  clientId: string | undefined;
  onChange: (id: string | undefined) => void;
  /** Aparece ao lado da busca, como o botão de cadastrar. */
  children?: React.ReactNode;
}) {
  const id = useId();
  const [text, setText] = useState("");
  const search = useDeferredValue(text.trim());
  const chosen = useQuery({
    queryKey: ["clients", clientId],
    queryFn: async () => (await getClient({ path: { id: clientId! }, throwOnError: true })).data,
    enabled: !!clientId,
  });
  const found = useQuery({
    queryKey: ["clients", "pick", search],
    queryFn: async ({ signal }) =>
      (await listClients({ query: { search, active: true, size: 6 }, signal, throwOnError: true })).data,
    enabled: !clientId && search.length >= 2,
    placeholderData: keepPreviousData,
  });

  if (clientId) {
    return (
      <div>
        <p className="mb-1.5 text-sm font-medium">Cliente</p>
        <div className="flex items-center justify-between gap-4 rounded-md border px-3 py-2">
          <span>
            {chosen.data?.name ?? (chosen.isError ? "Cliente não encontrado" : "Carregando…")}
            {chosen.data && (
              <span className="block text-sm text-muted-foreground tabular-nums">
                {maskPhone(chosen.data.phone ?? chosen.data.whatsapp ?? "")}
              </span>
            )}
          </span>
          <Button type="button" variant="outline" size="sm" onClick={() => onChange(undefined)}>
            Trocar
          </Button>
        </div>
      </div>
    );
  }

  return (
    <div>
      <Label htmlFor={id} className="mb-1.5">
        Cliente
      </Label>
      <div className="flex gap-2">
        <Input
          id={id}
          type="search"
          placeholder="Nome, telefone, e-mail ou CPF"
          maxLength={100}
          value={text}
          onChange={(event) => setText(event.target.value)}
          // Enter na busca não deve enviar o formulário.
          onKeyDown={(event) => event.key === "Enter" && event.preventDefault()}
        />
        {children}
      </div>
      {found.isError && <FormError error={found.error} />}
      {search.length >= 2 && found.data && (
        <ul aria-label="Clientes encontrados" className="mt-2 divide-y rounded-md border">
          {found.data.items.map((client) => (
            <li key={client.id}>
              <button
                type="button"
                className="flex w-full flex-wrap justify-between gap-x-4 px-3 py-2 text-left text-sm outline-none hover:bg-accent focus-visible:ring-[3px] focus-visible:ring-ring/50"
                onClick={() => onChange(client.id)}
              >
                <span className="font-medium">{client.name}</span>
                <span className="text-muted-foreground tabular-nums">{maskPhone(client.phone ?? client.whatsapp ?? "")}</span>
              </button>
            </li>
          ))}
          {found.data.items.length === 0 && (
            <li className="px-3 py-2 text-sm text-muted-foreground">Nenhum cliente encontrado.</li>
          )}
        </ul>
      )}
    </div>
  );
}
