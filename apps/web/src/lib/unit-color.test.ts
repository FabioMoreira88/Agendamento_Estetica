import { findColor, type UnitColor, type UnitSummary } from "@agendamento-estetica/api-client";
import { describe, expect, it } from "vitest";

const unit = (id: string, color: UnitColor): UnitSummary => ({
  id,
  name: id,
  timeZone: "America/Sao_Paulo",
  active: true,
  color,
});

describe("findColor", () => {
  const blue = unit("a", "BLUE");
  const green = unit("b", "GREEN");

  it("usa a cor da unidade escolhida", () => {
    expect(findColor(green, [blue, green])).toBe("GREEN");
  });

  it("fica no roxo quando a pessoa vê várias unidades", () => {
    expect(findColor(undefined, [blue, green])).toBe("PURPLE");
    expect(findColor(undefined, [])).toBe("PURPLE");
  });

  it("com uma unidade só, usa a cor dela sem precisar escolher", () => {
    expect(findColor(undefined, [blue])).toBe("BLUE");
  });
});
