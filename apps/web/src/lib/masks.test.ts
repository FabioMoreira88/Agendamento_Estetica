import { caretAfterMask, maskCpf, maskDocument, maskPhone, maskPostalCode } from "@agendamento-estetica/masks";
import { expect, it } from "vitest";

it.each([
  ["", ""],
  ["1", "(1"],
  ["119", "(11) 9"],
  ["1133334444", "(11) 3333-4444"],
  ["11987654321", "(11) 98765-4321"],
  ["(11) 98765-43210", "(11) 98765-4321"],
  ["+55 11 98765-4321", "(11) 98765-4321"],
  ["5511987654321", "(11) 98765-4321"],
  ["55991234567", "(55) 99123-4567"],
  ["(55) 99123-45678", "(55) 99123-4567"],
  ["08007771234", "0800 777 1234"],
  ["40041234", "4004-1234"],
  ["+351 912 345 678", "+351912345678"],
])("telefone %j vira %j", (typed, masked) => {
  expect(maskPhone(typed)).toBe(masked);
  expect(maskPhone(masked)).toBe(masked);
});

it("formata CPF, CNPJ e CEP, também pela metade", () => {
  expect([maskCpf("5299"), maskCpf("52998224725")]).toEqual(["529.9", "529.982.247-25"]);
  expect(maskDocument("52998224725")).toBe("529.982.247-25");
  expect(maskDocument("12345678000190")).toBe("12.345.678/0001-90");
  expect(maskDocument("12abc34501de35")).toBe("12.ABC.345/01DE-35");
  expect([maskPostalCode("01310"), maskPostalCode("01310100")]).toEqual(["01310", "01310-100"]);
});

it("apagar o último número não prende a tecla no separador", () => {
  for (let text = "(11) 98765-4321"; text; ) {
    const next = maskPhone(text.slice(0, -1));
    expect(next.length).toBeLessThan(text.length);
    text = next;
  }
});

it("mantém o cursor no lugar ao corrigir o meio do número", () => {
  // Apagou o 7 de (11) 98765-4321.
  const typed = "(11) 9865-4321";
  expect(maskPhone(typed)).toBe("(11) 9865-4321");
  expect(caretAfterMask(typed, 7, maskPhone(typed))).toBe(7);
  expect(caretAfterMask("119", 3, "(11) 9")).toBe(6);
});
