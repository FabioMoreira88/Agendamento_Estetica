"use client";

import { useId, useState } from "react";
import { BackLink } from "@/components/back-link";
import { PageHeader, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { STOCK_KIND_LABELS, type StockOperationKind } from "@/lib/labels";
import { MovementList } from "../movement-list";

const ALL = "ALL";

export default function MovementsPage() {
  return (
    <RequirePermission permission="stock:manage">
      <BackLink href="/estoque">Estoque</BackLink>
      <Movements />
    </RequirePermission>
  );
}

function Movements() {
  const { profile, unit } = useSession();
  const id = useId();
  const [kind, setKind] = useState(ALL);
  const [days, setDays] = useState({ from: "", to: "" });
  const query = {
    unitId: unit?.id,
    kind: kind === ALL ? undefined : (kind as StockOperationKind),
    from: days.from || undefined,
    to: days.to || undefined,
  };

  return (
    <>
      <PageHeader title="Movimentações do estoque" description="Tudo o que entrou e saiu, do mais novo para o mais antigo." />
      <div className="mb-4 flex flex-wrap items-end gap-3">
        <div>
          <Label htmlFor={`${id}-kind`} className="mb-1.5">
            Tipo
          </Label>
          <Select value={kind} onValueChange={setKind}>
            <SelectTrigger id={`${id}-kind`} className="bg-background">
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value={ALL}>Todos</SelectItem>
              {Object.entries(STOCK_KIND_LABELS).map(([value, label]) => (
                <SelectItem key={value} value={value}>
                  {label}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
        </div>
        <div>
          <Label htmlFor={`${id}-from`} className="mb-1.5">
            De
          </Label>
          <Input
            id={`${id}-from`}
            type="date"
            className="bg-background"
            max={days.to || undefined}
            value={days.from}
            onChange={(event) => setDays({ ...days, from: event.target.value })}
          />
        </div>
        <div>
          <Label htmlFor={`${id}-to`} className="mb-1.5">
            Até
          </Label>
          <Input
            id={`${id}-to`}
            type="date"
            className="bg-background"
            min={days.from || undefined}
            value={days.to}
            onChange={(event) => setDays({ ...days, to: event.target.value })}
          />
        </div>
      </div>
      <MovementList key={JSON.stringify(query)} query={query} showUnit={!unit && profile.units.length > 1} />
    </>
  );
}
