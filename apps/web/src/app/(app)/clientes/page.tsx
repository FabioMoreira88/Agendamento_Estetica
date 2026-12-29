"use client";

import { listClients } from "@agendamento-estetica/api-client";
import { maskPhone } from "@agendamento-estetica/masks";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { Plus } from "lucide-react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useDeferredValue, useState } from "react";
import { LoadError, PageHeader, Pagination, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { Skeleton } from "@/components/ui/skeleton";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { can } from "@/lib/access";
import { AccountMatches } from "./account-matches";
import { ClientDialog } from "./client-dialog";

export default function ClientsPage() {
  return (
    <RequirePermission permission="client:read">
      <Clients />
    </RequirePermission>
  );
}

function Clients() {
  const { profile } = useSession();
  const router = useRouter();
  const [search, setSearch] = useState("");
  const [status, setStatus] = useState("ativos");
  const [page, setPage] = useState(0);
  const [creating, setCreating] = useState(false);
  const query = {
    search: useDeferredValue(search.trim()) || undefined,
    active: status === "todos" ? undefined : status === "ativos",
  };
  const clients = useQuery({
    queryKey: ["clients", query, page],
    queryFn: async ({ signal }) =>
      (await listClients({ query: { ...query, page, size: 20 }, signal, throwOnError: true })).data,
    placeholderData: keepPreviousData,
  });

  return (
    <>
      <PageHeader title="Clientes" description="O cadastro é único e vale para todas as unidades.">
        {can(profile, "client:manage") && (
          <Button onClick={() => setCreating(true)}>
            <Plus /> Novo cliente
          </Button>
        )}
      </PageHeader>
      {can(profile, "client:manage") && <AccountMatches />}
      <div className="mb-4 flex flex-wrap gap-2">
        <Input
          type="search"
          aria-label="Buscar por nome, telefone, e-mail ou CPF"
          placeholder="Nome, telefone, e-mail ou CPF"
          className="bg-background sm:max-w-xs"
          maxLength={100}
          value={search}
          onChange={(event) => {
            setSearch(event.target.value);
            setPage(0);
          }}
        />
        <Select
          value={status}
          onValueChange={(value) => {
            setStatus(value);
            setPage(0);
          }}
        >
          <SelectTrigger aria-label="Situação" className="bg-background">
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value="ativos">Ativos</SelectItem>
            <SelectItem value="desativados">Desativados</SelectItem>
            <SelectItem value="todos">Ativos e desativados</SelectItem>
          </SelectContent>
        </Select>
      </div>

      {clients.isError ? (
        <LoadError error={clients.error} onRetry={() => clients.refetch()} />
      ) : !clients.data ? (
        <Skeleton className="h-64 w-full" />
      ) : clients.data.items.length === 0 ? (
        <p className="rounded-lg border bg-card p-6 text-muted-foreground">Nenhum cliente com estes filtros.</p>
      ) : (
        <>
          <div className="rounded-lg border bg-card" aria-busy={clients.isPlaceholderData}>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead className="pl-4">Nome</TableHead>
                  <TableHead>Telefone</TableHead>
                  <TableHead className="pr-4">E-mail</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {clients.data.items.map((client) => (
                  <TableRow key={client.id}>
                    <TableCell className="pl-4 whitespace-normal">
                      <Link
                        href={`/clientes/${client.id}`}
                        className="rounded-sm font-medium underline-offset-4 outline-none hover:underline focus-visible:ring-[3px] focus-visible:ring-ring/50"
                      >
                        {client.name}
                      </Link>
                      {!client.active && (
                        <Badge variant="outline" className="ml-2">
                          Desativado
                        </Badge>
                      )}
                    </TableCell>
                    <TableCell className="tabular-nums">{maskPhone(client.phone ?? client.whatsapp ?? "")}</TableCell>
                    <TableCell className="pr-4">{client.email}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </div>
          <Pagination {...clients.data} onChange={setPage} />
        </>
      )}
      {creating && (
        <ClientDialog onClose={() => setCreating(false)} onSaved={(client) => router.push(`/clientes/${client.id}`)} />
      )}
    </>
  );
}
