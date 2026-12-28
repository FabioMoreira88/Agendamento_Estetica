"use client";

import { useId, useState } from "react";
import { useSession } from "@/components/session-provider";
import { Label } from "@/components/ui/label";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { canInUnit, type PermissionCode } from "@/lib/access";

/** Unidade de uma tela que mostra uma de cada vez. Segue a escolhida no topo e, sem ela, pergunta na própria tela. */
export function useOneUnit(permission: PermissionCode) {
  const { profile, unit } = useSession();
  const [chosen, setChosen] = useState<string>();
  const units = profile.units.filter(({ id }) => canInUnit(profile, permission, id));
  const current = units.find(({ id }) => id === (unit?.id ?? chosen)) ?? (unit ? undefined : units[0]);
  return { unit: current, units: unit ? [] : units, choose: setChosen };
}

export function UnitPicker({ unit, units, choose }: ReturnType<typeof useOneUnit>) {
  const id = useId();
  if (units.length < 2) return null;
  return (
    <div>
      <Label htmlFor={id} className="mb-1.5">
        Unidade
      </Label>
      <Select value={unit?.id} onValueChange={choose}>
        <SelectTrigger id={id} className="bg-background">
          <SelectValue />
        </SelectTrigger>
        <SelectContent>
          {units.map((option) => (
            <SelectItem key={option.id} value={option.id}>
              {option.name}
            </SelectItem>
          ))}
        </SelectContent>
      </Select>
    </div>
  );
}
