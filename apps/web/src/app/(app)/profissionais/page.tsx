"use client";

import { listProfessionals } from "@agendamento-estetica/api-client";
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
import { canInUnit } from "@/lib/access";
import { usePage } from "@/lib/use-page";
import { ProfessionalDialog } from "./professional-dialog";

export default function ProfessionalsPage() {
  return (
    <RequirePermission permission="professional:read">
      <Professionals />
    </RequirePermission>
  );
}

function Professionals() {
  const { profile, unit } = useSession();
  const router = useRouter();
  const [search, setSearch] = useState("");
  const [status, setStatus] = useState("ativos");
  const [page, setPage] = usePage(unit?.id);
  const [creating, setCreating] = useState(false);
  const query = {
    search: useDeferredValue(search.trim()) || undefined,
    active: status === "todos" ? undefined : status === "ativos",
    unitId: unit?.id,
  };
  const professionals = useQuery({
    queryKey: ["professionals", query, page],
    queryFn: async ({ signal }) =>
      (await listProfessionals({ query: { ...query, page, size: 20 }, signal, throwOnError: true })).data,
    placeholderData: keepPreviousData,
  });

  return (
    <>
      <PageHeader title="Profissionais" description="Quem atende, o que faz e quando trabalha.">
        {profile.units.some(({ id }) => canInUnit(profile, "professional:manage", id)) && (
          <Button onClick={() => setCreating(true)}>
            <Plus /> Novo profissional
          </Button>
        )}
      </PageHeader>
      <div className="mb-4 flex flex-wrap gap-2">
        <Input
          type="search"
          aria-label="Buscar por nome ou especialidade"
          placeholder="Nome ou especialidade"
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

      {professionals.isError ? (
        <LoadError error={professionals.error} onRetry={() => professionals.refetch()} />
      ) : !professionals.data ? (
        <Skeleton className="h-64 w-full" />
      ) : professionals.data.items.length === 0 ? (
        <p className="rounded-lg border bg-card p-6 text-muted-foreground">Nenhum profissional com estes filtros.</p>
      ) : (
        <>
          <div className="rounded-lg border bg-card" aria-busy={professionals.isPlaceholderData}>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead className="pl-4">Nome</TableHead>
                  <TableHead>Serviços</TableHead>
                  <TableHead className="pr-4">Unidades</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {professionals.data.items.map((professional) => (
                  <TableRow key={professional.id}>
                    <TableCell className="min-w-40 pl-4 whitespace-normal">
                      <Link
                        href={`/profissionais/${professional.id}`}
                        className="rounded-sm font-medium underline-offset-4 outline-none hover:underline focus-visible:ring-[3px] focus-visible:ring-ring/50"
                      >
                        {professional.name}
                      </Link>
                      {!professional.active && (
                        <Badge variant="outline" className="ml-2">
                          Desativado
                        </Badge>
                      )}
                      <span className="block text-muted-foreground">{professional.specialties}</span>
                    </TableCell>
                    <TableCell className="whitespace-normal">
                      {professional.services.length === 0
                        ? "Nenhum"
                        : professional.services.length === 1
                          ? "1 serviço"
                          : `${professional.services.length} serviços`}
                    </TableCell>
                    <TableCell className="pr-4 whitespace-normal">
                      {professional.units.map(({ name }) => name).join(", ")}
                      {professional.schedule.length === 0 && (
                        <span className="block text-muted-foreground">Sem horários de trabalho</span>
                      )}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </div>
          <Pagination {...professionals.data} onChange={setPage} />
        </>
      )}
      {creating && (
        <ProfessionalDialog
          onClose={() => setCreating(false)}
          onSaved={({ id }) => router.push(`/profissionais/${id}`)}
        />
      )}
    </>
  );
}
