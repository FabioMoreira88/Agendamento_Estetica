import { TextField } from "@/components/form";

export function NewPasswordFields({ name, error, mismatch }: { name: string; error: unknown; mismatch: boolean }) {
  return (
    <>
      <TextField
        label="Nova senha"
        name={name}
        type="password"
        autoComplete="new-password"
        hint="Pelo menos 10 caracteres. Uma frase curta funciona bem."
        minLength={10}
        maxLength={128}
        required
        error={error}
      />
      <div>
        <TextField
          label="Repita a nova senha"
          name="confirmation"
          type="password"
          autoComplete="new-password"
          required
          aria-invalid={mismatch || undefined}
        />
        {mismatch && (
          <p role="alert" className="mt-1 text-sm text-destructive">
            As senhas não são iguais.
          </p>
        )}
      </div>
    </>
  );
}
