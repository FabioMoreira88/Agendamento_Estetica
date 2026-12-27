"use client";

import { useId } from "react";
import { Alert, AlertDescription } from "@/components/ui/alert";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { fieldError, toProblem } from "@/lib/problem";

/** Campo com rótulo, dica e o erro que a API devolveu para ele. */
export function TextField({
  label,
  hint,
  error,
  name,
  className,
  ...props
}: { label: string; name: string; hint?: string; error?: unknown } & React.ComponentProps<typeof Input>) {
  const id = useId();
  const message = fieldError(error, name);
  const describedBy = [hint && `${id}-hint`, message && `${id}-error`].filter(Boolean).join(" ") || undefined;
  return (
    <div className={className}>
      <Label htmlFor={id} className="mb-1.5">
        {label}
      </Label>
      <Input id={id} name={name} aria-invalid={message ? true : undefined} aria-describedby={describedBy} {...props} />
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
