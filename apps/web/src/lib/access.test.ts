import type { Profile } from "@agendamento-estetica/api-client";
import { describe, expect, it } from "vitest";
import { can, canEverywhere, canInUnit, hasEveryUnit, safeReturnPath } from "./access";

it("diferencia a permissão de uma unidade da que vale em todas", () => {
  const profile = (unitId?: string): Profile => ({
    id: "1",
    name: "Ana",
    email: "ana@teste.local",
    version: 0,
    units: [],
    commissionsEnabled: true,
    access: [{ role: "MANAGER", unitId, permissions: ["resource:manage"] }],
  });
  expect(can(profile("a"), "resource:manage")).toBe(true);
  expect(canInUnit(profile("a"), "resource:manage", "a")).toBe(true);
  expect(canInUnit(profile("a"), "resource:manage", "b")).toBe(false);
  expect(canEverywhere(profile("a"), "resource:manage")).toBe(false);
  expect(canInUnit(profile(), "resource:manage", "b")).toBe(true);
  expect(canEverywhere(profile(), "resource:manage")).toBe(true);
});

it("só conta o cliente em todas as unidades quando ele tem permissões", () => {
  const client = (permissions: string[]): Profile => ({
    id: "1",
    name: "Lia",
    email: "lia@teste.local",
    version: 0,
    units: [],
    commissionsEnabled: true,
    access: [{ role: "CLIENT", permissions }],
  });
  expect(hasEveryUnit(client([]))).toBe(false);
  expect(hasEveryUnit(client(["catalog:read"]))).toBe(true);
});

describe("safeReturnPath", () => {
  it("mantém caminhos do próprio site", () => {
    expect(safeReturnPath("/usuarios?page=2")).toBe("/usuarios?page=2");
  });

  it.each([null, "", "usuarios", "https://exemplo.com", "//exemplo.com", "/\\exemplo.com", "/\t/exemplo.com", "//"])(
    "troca %j pela página inicial",
    (path) => {
      expect(safeReturnPath(path)).toBe("/");
    },
  );
});
