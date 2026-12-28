"use client";

import { findPostalCode, type Address } from "@agendamento-estetica/api-client";
import { useQueryClient } from "@tanstack/react-query";
import { useId, useRef, useState } from "react";
import { text, TextField } from "@/components/form";
import { Label } from "@/components/ui/label";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { fillAddress } from "@/lib/address";
import { STATES } from "@/lib/labels";
import { toProblem } from "@/lib/problem";

const NO_STATE = "nenhum";
const POSTAL_CODE_LENGTH = 8;

/** Campos de endereço para um formulário com seis colunas. O CEP preenche os outros. */
export function AddressFields({ address, error }: { address: Address | undefined; error: unknown }) {
  const id = useId();
  const queryClient = useQueryClient();
  const [values, setValues] = useState<Address>(address ?? {});
  const [message, setMessage] = useState<string>();
  // O que não foi digitado aqui: veio do cadastro ou da última consulta.
  const known = useRef<Address>(address ?? {});
  const wanted = useRef(onlyDigits(address?.postalCode));

  const search = async (postalCode: string) => {
    const digits = onlyDigits(postalCode);
    if (digits === wanted.current) return;
    wanted.current = digits;
    setMessage(undefined);
    if (digits.length !== POSTAL_CODE_LENGTH) return;
    setMessage("Buscando o endereço…");
    let result: string | undefined;
    try {
      const found = await queryClient.fetchQuery({
        queryKey: ["postal-code", digits],
        queryFn: async () =>
          (await findPostalCode({ path: { postalCode: digits }, throwOnError: true })).data,
        staleTime: Infinity,
        retry: false,
      });
      if (wanted.current !== digits) return;
      const before = known.current;
      known.current = found;
      setValues((current) => fillAddress(current, found, before));
    } catch (failure) {
      result = toProblem(failure).detail;
    }
    // Enquanto esta consulta esperava, a pessoa pode ter digitado outro CEP.
    if (wanted.current === digits) setMessage(result);
  };

  const change = (name: keyof Address, value: string | undefined) =>
    setValues((current) => ({ ...current, [name]: value }));
  const field = (name: keyof Address, label: string, maxLength: number, className: string) => (
    <TextField
      className={className}
      label={label}
      name={`address.${name}`}
      value={values[name] ?? ""}
      onChange={(event) => change(name, event.target.value)}
      maxLength={maxLength}
      error={error}
    />
  );
  return (
    <>
      <TextField
        className="sm:col-span-2"
        label="CEP"
        name="address.postalCode"
        inputMode="numeric"
        value={values.postalCode ?? ""}
        onChange={(event) => {
          change("postalCode", event.target.value);
          search(event.target.value);
        }}
        maxLength={9}
        hint={message}
        error={error}
      />
      <p role="status" className="sr-only">
        {message}
      </p>
      {field("street", "Rua", 200, "sm:col-span-4")}
      {field("number", "Número", 20, "sm:col-span-2")}
      {field("complement", "Complemento", 100, "sm:col-span-4")}
      {field("district", "Bairro", 100, "sm:col-span-2")}
      {field("city", "Cidade", 100, "sm:col-span-2")}
      <div className="sm:col-span-2">
        <Label htmlFor={id} className="mb-1.5">
          Estado
        </Label>
        <Select
          name="address.state"
          value={values.state ?? NO_STATE}
          onValueChange={(state) => change("state", state === NO_STATE ? undefined : state)}
        >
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

const onlyDigits = (value = "") => value.replace(/\D/g, "");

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
