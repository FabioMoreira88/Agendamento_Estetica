import { describe, expect, it } from "vitest";
import { fileName, formatCell } from "./reports";

describe("formatCell", () => {
  it("mostra cada tipo de valor do jeito que a pessoa lê", () => {
    expect(formatCell(1234.5, "MONEY")).toBe("R$\u00a01.234,50");
    expect(formatCell(1000.25, "QUANTITY")).toBe("1.000,25");
    expect(formatCell(62.5, "PERCENT")).toBe("62,5%");
    expect(formatCell("2027-01-04", "DATE")).toBe("04/01/2027");
    expect(formatCell("2027-01-04T09:00:00", "DATE_TIME")).toBe("04/01/2027, 09:00");
    expect(formatCell("=Clara", "TEXT")).toBe("=Clara");
    expect(formatCell(null, "MONEY")).toBe("");
  });
});

describe("fileName", () => {
  it("lê o nome com acentos", () => {
    expect(fileName("attachment; filename=\"=?UTF-8?Q?x?=\"; filename*=UTF-8''Comiss%C3%B5es%202027.pdf")).toBe(
      "Comissões 2027.pdf",
    );
    expect(fileName(null)).toBeUndefined();
  });
});
