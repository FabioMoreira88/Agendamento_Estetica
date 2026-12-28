import { Field } from "./field";

const TIME = /^([01]\d|2[0-3]):[0-5]\d$/;

export const isTime = (text: string) => TIME.test(text);

/** Hora digitada só com números. Os dois pontos entram sozinhos. */
export function TimeField({ label, value, onChange }: { label: string; value: string; onChange: (time: string) => void }) {
  return (
    <Field
      label={label}
      value={value}
      placeholder="00:00"
      keyboardType="number-pad"
      maxLength={5}
      onChangeText={(text) => {
        const digits = text.replace(/\D/g, "").slice(0, 4);
        onChange(digits.length > 2 ? `${digits.slice(0, 2)}:${digits.slice(2)}` : digits);
      }}
      error={value.length === 5 && !isTime(value) ? "Informe uma hora entre 00:00 e 23:59." : undefined}
    />
  );
}
