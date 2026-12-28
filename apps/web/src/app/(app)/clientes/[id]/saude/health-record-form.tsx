"use client";

import { saveHealthRecord, type HealthRecord, type HealthRecordVersion } from "@agendamento-estetica/api-client";
import { useMutation } from "@tanstack/react-query";
import { toast } from "sonner";
import { FormError, SelectField, text, TextAreaField } from "@/components/form";
import { Button } from "@/components/ui/button";
import { PREGNANCY_LABELS, type Pregnancy } from "@/lib/labels";

const NOT_ASKED = "NOT_ASKED";

const QUESTIONS = [
  { name: "allergies", label: "Alergias" },
  { name: "medications", label: "Medicamentos em uso, inclusive ácidos e tratamentos de pele" },
  { name: "conditions", label: "Doenças e condições de saúde" },
  { name: "procedures", label: "Cirurgias e procedimentos recentes" },
  { name: "careNotes", label: "Outros cuidados" },
] as const;

export function HealthRecordForm({
  clientId,
  current,
  onClose,
  onSaved,
}: {
  clientId: string;
  current: HealthRecordVersion | undefined;
  onClose: () => void;
  onSaved: (record: HealthRecord) => void;
}) {
  const mutation = useMutation({
    mutationFn: async (form: FormData) => {
      const pregnancy = text(form, "pregnancy");
      const { data } = await saveHealthRecord({
        path: { clientId },
        body: {
          version: current?.version ?? 0,
          allergies: text(form, "allergies"),
          medications: text(form, "medications"),
          conditions: text(form, "conditions"),
          procedures: text(form, "procedures"),
          careNotes: text(form, "careNotes"),
          pregnancy: pregnancy === NOT_ASKED ? undefined : (pregnancy as Pregnancy),
        },
        throwOnError: true,
      });
      return data;
    },
    onSuccess: (saved) => {
      toast.success("Ficha de saúde salva");
      onSaved(saved);
    },
    // As respostas não ficam na memória depois de salvar.
    gcTime: 0,
  });

  return (
    <form
      method="post"
      autoComplete="off"
      className="grid grid-cols-1 gap-5 rounded-lg border bg-card p-6 sm:grid-cols-2"
      onSubmit={(event) => {
        event.preventDefault();
        mutation.mutate(new FormData(event.currentTarget));
      }}
    >
      <p className="text-sm text-muted-foreground sm:col-span-2">
        Se o cliente disser que não tem, escreva Nenhuma. Um campo vazio aparece como Não perguntado.
      </p>
      {QUESTIONS.map(({ name, label }) => (
        <TextAreaField
          key={name}
          label={label}
          name={name}
          defaultValue={current?.[name]}
          maxLength={2000}
          error={mutation.error}
        />
      ))}
      <SelectField
        label="Gestação ou amamentação"
        name="pregnancy"
        defaultValue={current?.pregnancy ?? NOT_ASKED}
        options={[
          { value: NOT_ASKED, label: "Não perguntado" },
          ...Object.entries(PREGNANCY_LABELS).map(([value, label]) => ({ value, label })),
        ]}
      />
      {mutation.isError && (
        <div className="sm:col-span-2">
          <FormError error={mutation.error} />
        </div>
      )}
      <div className="flex justify-end gap-2 sm:col-span-2">
        <Button type="button" variant="outline" onClick={onClose}>
          Cancelar
        </Button>
        <Button type="submit" disabled={mutation.isPending}>
          Salvar ficha
        </Button>
      </div>
    </form>
  );
}
