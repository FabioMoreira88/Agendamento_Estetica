import { describe, expect, it } from "vitest";
import { describeDifference } from "./cash";

describe("describeDifference", () => {
  it("diz se sobrou ou faltou, sempre com valor positivo", () => {
    expect(describeDifference(5.5)).toMatch(/^Sobraram R\$\s5,50$/);
    expect(describeDifference(-5.5)).toMatch(/^Faltaram R\$\s5,50$/);
    expect(describeDifference(0)).toBe("Sem diferença");
  });
});
