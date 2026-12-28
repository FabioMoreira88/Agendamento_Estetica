import type { StockItem } from "@agendamento-estetica/api-client";
import { describe, expect, it } from "vitest";
import { formatQuantity, mainAlerts, parseQuantity, QUANTITY_INPUT, stockParts } from "./stock";

const accepts = (text: string) => new RegExp(`^(?:${QUANTITY_INPUT.pattern})$`, "v").test(text);

describe("estoque", () => {
  it("lê quantidades com milhares e decimais", () => {
    expect(parseQuantity("1.500")).toBe(1500);
    expect(parseQuantity("1.500,25")).toBe(1500.25);
    expect(parseQuantity("2,5")).toBe(2.5);
    expect(parseQuantity("")).toBeUndefined();
    expect(["1.500", "1.500,25", "2,5", "10"].every(accepts)).toBe(true);
    expect(["1.5", "2,5555", "-1", "1.50"].some(accepts)).toBe(false);
  });

  it("mostra a quantidade com a medida", () => {
    expect(formatQuantity(-1040.5, "MILLILITER")).toBe("-1.040,5 ml");
  });

  it("não repete o aviso de um saldo negativo", () => {
    expect(mainAlerts(["NEGATIVE", "BELOW_MINIMUM", "EXPIRING"])).toEqual(["NEGATIVE", "EXPIRING"]);
    expect(mainAlerts(["BELOW_MINIMUM"])).toEqual(["BELOW_MINIMUM"]);
  });

  it("separa o saldo por lote", () => {
    const lot = { id: "l", code: "A", expiresOn: "2027-03-01", quantity: 4, expired: false };
    const item = (lots: StockItem["lots"], withoutLot: number) => ({ lots, withoutLot }) as StockItem;
    expect(stockParts(item([], 0))).toEqual([{ label: "Saldo", quantity: 0 }]);
    expect(stockParts(item([lot], 0))).toEqual([{ lotId: "l", label: "Lote A, validade 01/03/2027", quantity: 4 }]);
    expect(stockParts(item([lot], -2))[1]).toEqual({ label: "Sem validade informada", quantity: -2 });
  });
});
