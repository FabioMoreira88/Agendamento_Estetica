"use client";

import { useId } from "react";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";

const ANY = "ANY";

export type Period = { from: string; to: string };

/** Um campo vazio mantém a data anterior, porque o período é obrigatório. */
export function PeriodFields({ period, onChange }: { period: Period; onChange: (period: Period) => void }) {
  const id = useId();
  return (["from", "to"] as const).map((side) => (
    <div key={side}>
      <Label htmlFor={`${id}-${side}`} className="mb-1.5">
        {side === "from" ? "De" : "Até"}
      </Label>
      <Input
        id={`${id}-${side}`}
        type="date"
        className="bg-background"
        value={period[side]}
        onChange={({ target }) => target.value && onChange({ ...period, [side]: target.value })}
      />
    </div>
  ));
}

export function OptionFilter({
  label,
  options,
  value,
  onChange,
}: {
  label: string;
  options: { id: string; name: string }[];
  value: string | undefined;
  onChange: (id: string | undefined) => void;
}) {
  const id = useId();
  return (
    <div className="max-w-full">
      <Label htmlFor={id} className="mb-1.5">
        {label}
      </Label>
      <Select value={value ?? ANY} onValueChange={(next) => onChange(next === ANY ? undefined : next)}>
        <SelectTrigger id={id} className="max-w-full bg-background">
          <SelectValue />
        </SelectTrigger>
        <SelectContent>
          <SelectItem value={ANY}>Todos</SelectItem>
          {options.map((option) => (
            <SelectItem key={option.id} value={option.id}>
              {option.name}
            </SelectItem>
          ))}
        </SelectContent>
      </Select>
    </div>
  );
}
