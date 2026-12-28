"use client";

import type { Address } from "@agendamento-estetica/api-client";
import { useId } from "react";
import { text, TextField } from "@/components/form";
import { Label } from "@/components/ui/label";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { STATES } from "@/lib/labels";

const NO_STATE = "nenhum";

/** Campos de endereço para um formulário com seis colunas. */
export function AddressFields({ address, error }: { address: Address | undefined; error: unknown }) {
  const id = useId();
  const field = (name: keyof Address, label: string, maxLength: number, className: string) => (
    <TextField
      className={className}
      label={label}
      name={`address.${name}`}
      inputMode={name === "postalCode" ? "numeric" : undefined}
      defaultValue={address?.[name]}
      maxLength={maxLength}
      error={error}
    />
  );
  return (
    <>
      {field("postalCode", "CEP", 9, "sm:col-span-2")}
      {field("street", "Rua", 200, "sm:col-span-4")}
      {field("number", "Número", 20, "sm:col-span-2")}
      {field("complement", "Complemento", 100, "sm:col-span-4")}
      {field("district", "Bairro", 100, "sm:col-span-2")}
      {field("city", "Cidade", 100, "sm:col-span-2")}
      <div className="sm:col-span-2">
        <Label htmlFor={id} className="mb-1.5">
          Estado
        </Label>
        <Select name="address.state" defaultValue={address?.state ?? NO_STATE}>
          <SelectTrigger id={id} className="w-full">
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value={NO_STATE}>Não informado</SelectItem>
            {STATES.map((code) => (
              <SelectItem key={code} value={code}>
                {code}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
      </div>
    </>
  );
}

export function readAddress(form: FormData): Address {
  const optional = (name: keyof Address) => text(form, `address.${name}`) || undefined;
  const state = optional("state");
  return {
    postalCode: optional("postalCode"),
    street: optional("street"),
    number: optional("number"),
    complement: optional("complement"),
    district: optional("district"),
    city: optional("city"),
    state: state === NO_STATE ? undefined : state,
  };
}
