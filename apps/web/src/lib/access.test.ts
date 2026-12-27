import { describe, expect, it } from "vitest";
import { safeReturnPath } from "./access";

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
