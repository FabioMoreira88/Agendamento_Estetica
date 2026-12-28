import { expect, it } from "vitest";
import { fillAddress } from "./address";

const before = { street: "Rua A", district: "Centro", city: "Santos", state: "SP" };
const typed = { ...before, postalCode: "01001-000", number: "10", complement: "Sala 2" };

it("troca o endereço e mantém o número e o complemento", () => {
  const found = { street: "Praça da Sé", district: "Sé", city: "São Paulo", state: "SP" };
  expect(fillAddress(typed, found, before)).toEqual({ ...typed, ...found });
});

it("com o CEP de uma cidade inteira, tira a rua antiga e mantém a que a pessoa digitou", () => {
  const found = { city: "Piedade", state: "SP" };
  expect(fillAddress({ ...typed, street: "Rua Nova" }, found, before)).toMatchObject({
    street: "Rua Nova",
    district: undefined,
    city: "Piedade",
  });
});
