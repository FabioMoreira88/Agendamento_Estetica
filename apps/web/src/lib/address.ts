import type { Address, PostalCodeAddress } from "@agendamento-estetica/api-client";

/**
 * Põe no formulário o endereço de um CEP. O CEP de uma cidade pequena não diz a rua nem o bairro: o que a pessoa digitou
 * fica, e o que era do endereço anterior sai.
 *
 * @param before o que já estava no formulário sem ter sido digitado
 */
export function fillAddress(current: Address, found: PostalCodeAddress, before: Address): Address {
  const keepTyped = (name: "street" | "district") =>
    found[name] ?? (current[name] === before[name] ? undefined : current[name]);
  return {
    ...current,
    street: keepTyped("street"),
    district: keepTyped("district"),
    city: found.city,
    state: found.state,
  };
}
