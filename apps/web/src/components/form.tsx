"use client";

import {
  caretAfterMask,
  maskCpf,
  maskDocument,
  maskPhone,
  maskPostalCode,
} from "@agendamento-estetica/masks";
import { useId } from "react";
import { Alert, AlertDescription } from "@/components/ui/alert";
import { Checkbox } from "@/components/ui/checkbox";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import { Textarea } from "@/components/ui/textarea";
import { fieldError, toProblem } from "@/lib/problem";
import { cn } from "@/lib/utils";

type FieldProps = {
  label: string;
  name: string;
  hint?: string;
  error?: unknown;
  className?: string;
};

type ControlProps = Pick<
  React.ComponentProps<"input">,
  "id" | "name" | "aria-invalid" | "aria-describedby"
>;

/** Campo com rótulo, dica e o erro que a API devolveu para ele. */
export function TextField({
  label,
  name,
  hint,
  error,
  className,
  ...props
}: FieldProps & React.ComponentProps<"input">) {
  return (
    <Field {...{ label, name, hint, error, className }}>
      {(control) => <Input {...control} {...props} />}
    </Field>
  );
}

/** Os campos com máscara. O texto vai para a API com a pontuação, e ela guarda só os números. */
const MASKS = {
  phone: { mask: maskPhone, type: "tel", inputMode: "tel", maxLength: 20 },
  cpf: { mask: maskCpf, type: "text", inputMode: "numeric", maxLength: 14 },
  // O CNPJ novo também tem letras.
  document: {
    mask: maskDocument,
    type: "text",
    inputMode: "text",
    maxLength: 18,
  },
  postalCode: {
    mask: maskPostalCode,
    type: "text",
    inputMode: "numeric",
    maxLength: 10,
  },
} as const;

export function MaskedField({
  format,
  value,
  defaultValue,
  onChange,
  ...props
}: FieldProps & { format: keyof typeof MASKS } & Omit<
    React.ComponentProps<"input">,
    "value" | "defaultValue"
  > & { value?: string; defaultValue?: string }) {
  const { mask, ...input } = MASKS[format];
  return (
    <TextField
      {...input}
      {...props}
      value={value === undefined ? undefined : mask(value)}
      defaultValue={defaultValue === undefined ? undefined : mask(defaultValue)}
      onChange={(event) => {
        const field = event.currentTarget;
        const typed = field.value;
        const caret = field.selectionStart ?? typed.length;
        field.value = mask(typed);
        const position = caretAfterMask(typed, caret, field.value);
        field.setSelectionRange(position, position);
        onChange?.(event);
      }}
    />
  );
}

export function TextAreaField({
  label,
  name,
  hint,
  error,
  className,
  ...props
}: FieldProps & React.ComponentProps<"textarea">) {
  return (
    <Field {...{ label, name, hint, error, className }}>
      {(control) => <Textarea {...control} {...props} />}
    </Field>
  );
}

/** O valor escolhido vai no FormData com o nome do campo. */
export function SelectField({
  label,
  name,
  hint,
  error,
  className,
  options,
  placeholder,
  ...props
}: FieldProps & {
  options: { value: string; label: string }[];
  placeholder?: string;
  defaultValue?: string;
  required?: boolean;
  onValueChange?: (value: string) => void;
}) {
  return (
    <Field {...{ label, name, hint, error, className }}>
      {({ name: field, ...control }) => (
        <Select name={field} {...props}>
          <SelectTrigger {...control} className="w-full">
            <SelectValue placeholder={placeholder} />
          </SelectTrigger>
          <SelectContent>
            {options.map((option) => (
              <SelectItem key={option.value} value={option.value}>
                {option.label}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
      )}
    </Field>
  );
}

/**
 * As opções marcadas vão no FormData com o mesmo nome; leia com getAll.
 * Com `group`, elas aparecem separadas sob esse título, na ordem em que cada grupo surge.
 */
export function CheckboxGroup({
  label,
  name,
  options,
  selected,
  empty,
  error,
  className,
}: Omit<FieldProps, "hint"> & {
  options: { value: string; label: string; group?: string }[];
  selected: ReadonlySet<string>;
  empty: string;
}) {
  const id = useId();
  const groups = [...new Set(options.map(({ group }) => group))];
  const grouped = groups.some(Boolean);
  const message = fieldError(error, name);
  return (
    <fieldset className={className}>
      <legend className="mb-1.5 text-sm font-medium">{label}</legend>
      {options.length === 0 ? (
        <p className="text-sm text-muted-foreground">{empty}</p>
      ) : (
        <div
          className={cn(
            "overflow-y-auto p-0.5",
            grouped ? "grid max-h-80 gap-4" : "max-h-48",
          )}
        >
          {groups.map((group, index) => (
            <div
              key={group ?? ""}
              role={group && "group"}
              aria-labelledby={group && `${id}-group-${index}`}
              className="grid gap-2"
            >
              {group && (
                <p
                  id={`${id}-group-${index}`}
                  className="text-sm text-muted-foreground"
                >
                  {group}
                </p>
              )}
              <div className="flex flex-wrap gap-x-6 gap-y-2">
                {options
                  .filter((option) => option.group === group)
                  .map((option) => (
                    <div key={option.value} className="flex items-center gap-2">
                      <Checkbox
                        id={`${id}-${option.value}`}
                        name={name}
                        value={option.value}
                        defaultChecked={selected.has(option.value)}
                      />
                      <Label
                        htmlFor={`${id}-${option.value}`}
                        className="font-normal"
                      >
                        {option.label}
                      </Label>
                    </div>
                  ))}
              </div>
            </div>
          ))}
        </div>
      )}
      {message && (
        <p className="mt-1 text-sm text-destructive">
          Escolha pelo menos uma opção.
        </p>
      )}
    </fieldset>
  );
}

function Field({
  label,
  name,
  hint,
  error,
  className,
  children,
}: FieldProps & { children: (control: ControlProps) => React.ReactNode }) {
  const id = useId();
  const message = fieldError(error, name);
  const describedBy =
    [hint && `${id}-hint`, message && `${id}-error`]
      .filter(Boolean)
      .join(" ") || undefined;
  return (
    <div className={className}>
      <Label htmlFor={id} className="mb-1.5">
        {label}
      </Label>
      {children({
        id,
        name,
        "aria-invalid": message ? true : undefined,
        "aria-describedby": describedBy,
      })}
      {hint && (
        <p id={`${id}-hint`} className="mt-1 text-xs text-muted-foreground">
          {hint}
        </p>
      )}
      {message && (
        <p id={`${id}-error`} className="mt-1 text-sm text-destructive">
          O valor {message}.
        </p>
      )}
    </div>
  );
}

export function FormError({ error }: { error: unknown }) {
  if (!error) return null;
  return (
    <Alert variant="destructive">
      <AlertDescription>{toProblem(error).detail}</AlertDescription>
    </Alert>
  );
}

/** Texto de um campo, sem espaços nas pontas. */
export function text(form: FormData, name: string): string {
  const value = form.get(name);
  return typeof value === "string" ? value.trim() : "";
}
