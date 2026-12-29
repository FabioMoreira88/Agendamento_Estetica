import type { UnitSummary } from "@agendamento-estetica/api-client";
import { expect, it } from "vitest";
import { findImage } from "./unit-image";

const unit = (id: string) => ({ id, name: id }) as UnitSummary;
const [centro, jardins] = [unit("centro"), unit("jardins")];
const own = { id: "1", unitId: "centro" };
const company = { id: "2" };

it("usa a imagem da unidade e, sem ela, a da empresa", () => {
  expect(findImage([own, company], centro, [centro, jardins])).toBe(own);
  expect(findImage([own, company], jardins, [centro, jardins])).toBe(company);
  expect(findImage([own], jardins, [centro, jardins])).toBeUndefined();
});

it("sem unidade escolhida, usa a da empresa ou a da única unidade", () => {
  expect(findImage([own, company], undefined, [centro])).toBe(company);
  expect(findImage([own], undefined, [centro])).toBe(own);
  expect(findImage([own], undefined, [centro, jardins])).toBeUndefined();
});
