import type { AuditLogResponse } from "@agendamento-estetica/api-client";
import { describe, expect, it } from "vitest";
import { dayBoundary, describeChanges } from "./audit";

const names = { units: new Map([["u1", "Centro"]]), permissions: new Map([["audit:read", "Ver a auditoria"]]) };
const describeLog = (changes: unknown, action = "user.updated") =>
  describeChanges({ action, changes } as AuditLogResponse, names);

describe("describeChanges", () => {
  it("mostra os valores antes e depois", () => {
    expect(describeLog({ active: { before: true, after: false } })).toEqual(["Ativo: de sim para não"]);
  });

  it("mostra só o nome do campo quando a API omite os valores", () => {
    expect(describeLog({ phone: {} })).toEqual(["Telefone"]);
  });

  it("traduz perfis, unidades e permissões", () => {
    expect(
      describeLog({
        roles: { before: [{ role: "RECEPTIONIST", unitId: "u1" }], after: [{ role: "MANAGER" }] },
        MANAGER: { before: [], after: ["audit:read"] },
      }),
    ).toEqual([
      "Perfis: de Recepcionista (Centro) para Gerente (todas as unidades)",
      "Gerente: de vazio para Ver a auditoria",
    ]);
  });

  it("em um cadastro novo, mostra só o que foi preenchido", () => {
    const changes = { name: { after: "Centro" }, address: { after: {} } };
    expect(describeLog(changes, "unit.created")).toEqual(["Nome: Centro"]);
  });
});

describe("dayBoundary", () => {
  it("usa o começo do dia no fuso local", () => {
    expect(dayBoundary("2026-12-31", 1)).toBe(new Date(2027, 0, 1).toISOString());
    expect(dayBoundary("")).toBeUndefined();
  });
});
