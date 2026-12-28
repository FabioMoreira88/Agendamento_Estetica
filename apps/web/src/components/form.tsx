"use client";

import { useId } from "react";
import { Alert, AlertDescription } from "@/components/ui/alert";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { Textarea } from "@/components/ui/textarea";
import { fieldError, toProblem } from "@/lib/problem";

type FieldProps = { label: string; name: string; hint?: string; error?: unknown; className?: string };

type ControlProps = Pick<React.ComponentProps<"input">, "id" | "name" | "aria-invalid" | "aria-describedby">;

/** Campo com rótulo, dica e o erro que a API devolveu para ele. */
export function TextField({ label, name, hint, error, className, ...props }: FieldProps & React.ComponentProps<"input">) {
  return (
    <Field {...{ label, name, hint, error, className }}>{(control) => <Input {...control} {...props} />}</Field>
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
    <Field {...{ label, name, hint, error, className }}>{(control) => <Textarea {...control} {...props} />}</Field>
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
  const describedBy = [hint && `${id}-hint`, message && `${id}-error`].filter(Boolean).join(" ") || undefined;
  return (
    <div className={className}>
      <Label htmlFor={id} className="mb-1.5">
        {label}
      </Label>
      {children({ id, name, "aria-invalid": message ? true : undefined, "aria-describedby": describedBy })}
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
