import { describe, expect, it } from "vitest";
import { sumNet } from "./card";

describe("sumNet", () => {
  it("soma sem erro de arredondamento e aceita descontos", () => {
    expect(sumNet([{ net: 0.1 }, { net: 0.2 }])).toBe(0.3);
    expect(sumNet([{ net: 60 }, { net: -27.55 }])).toBe(32.45);
    expect(sumNet([])).toBe(0);
  });
});
