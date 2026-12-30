import { UNIT_COLORS, type UnitColor } from "@agendamento-estetica/api-client";
import { Check } from "lucide-react";
import { swatch } from "@/lib/unit-color";

export function ColorPicker({ value, onChange }: { value: UnitColor; onChange: (color: UnitColor) => void }) {
  return (
    <fieldset className="sm:col-span-6">
      <legend className="mb-1.5 text-sm font-medium">Cor</legend>
      <div className="grid grid-cols-4 gap-2 sm:grid-cols-8">
        {(Object.keys(UNIT_COLORS) as UnitColor[]).map((color) => (
          <label
            key={color}
            className="flex cursor-pointer flex-col items-center gap-1 rounded-md border border-transparent px-1 py-2 text-xs has-checked:border-input has-checked:bg-accent has-checked:font-medium has-focus-visible:ring-2 has-focus-visible:ring-ring"
          >
            <input
              type="radio"
              name="color"
              value={color}
              checked={color === value}
              onChange={() => onChange(color)}
              className="sr-only"
            />
            <span
              aria-hidden
              className="flex size-9 items-center justify-center rounded-full text-white dark:ring-1 dark:ring-white/40"
              style={{ backgroundColor: swatch(color) }}
            >
              {color === value && <Check className="size-5" />}
            </span>
            {UNIT_COLORS[color].label}
          </label>
        ))}
      </div>
      <p className="mt-1.5 text-sm text-muted-foreground">
        Muda o tom do sistema para quem está nesta unidade e do aplicativo para os clientes dela.
      </p>
    </fieldset>
  );
}
