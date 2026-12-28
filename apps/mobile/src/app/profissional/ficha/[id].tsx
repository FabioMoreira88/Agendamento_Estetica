import { saveHealthRecord, type HealthRecord, type HealthRecordVersion } from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useLocalSearchParams } from "expo-router";
import { useState } from "react";
import { View } from "react-native";
import { Button } from "@/components/button";
import { Card } from "@/components/card";
import { Choice } from "@/components/choice";
import { FormError, Loaded, Notice } from "@/components/feedback";
import { Field } from "@/components/field";
import { Screen } from "@/components/screen";
import { Text } from "@/components/text";
import { fieldError } from "@/lib/problem";
import { healthRecordQuery } from "@/lib/work";

type Pregnancy = NonNullable<HealthRecordVersion["pregnancy"]>;

const PREGNANCY: Record<Pregnancy, string> = { NO: "Não", PREGNANT: "Gestante", BREASTFEEDING: "Amamentando" };
const NOT_ASKED = "NOT_ASKED";
const WHEN = new Intl.DateTimeFormat("pt-BR", { dateStyle: "short", timeStyle: "short" });

const QUESTIONS = [
  { name: "allergies", label: "Alergias" },
  { name: "medications", label: "Medicamentos em uso, inclusive ácidos e tratamentos de pele" },
  { name: "conditions", label: "Doenças e condições de saúde" },
  { name: "procedures", label: "Cirurgias e procedimentos recentes" },
  { name: "careNotes", label: "Outros cuidados" },
] as const;

export default function HealthRecordScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const record = useQuery(healthRecordQuery(id));
  const [editing, setEditing] = useState(false);
  return (
    <Screen>
      <Loaded query={record}>
        {(data) =>
          editing ? (
            <RecordForm record={data} onClose={() => setEditing(false)} />
          ) : (
            <Record record={data} onEdit={() => setEditing(true)} />
          )
        }
      </Loaded>
    </Screen>
  );
}

function Record({ record: { client, consented, versions }, onEdit }: { record: HealthRecord; onEdit: () => void }) {
  const [showPrevious, setShowPrevious] = useState(false);
  const [current, ...previous] = versions;
  return (
    <>
      <View>
        <Text variant="title">{client.name}</Text>
        <Text variant="small" tone="muted">
          Cada abertura desta tela fica registrada na auditoria.
        </Text>
      </View>
      {!consented ? (
        <Notice>
          O cliente ainda não autorizou guardar dados de saúde ou retirou a autorização. Ele aceita o termo pelo
          aplicativo, ou a recepção registra o aceite.
        </Notice>
      ) : (
        <>
          {current ? <Answers version={current} /> : <Text tone="muted">Ficha ainda não preenchida.</Text>}
          <Button onPress={onEdit}>{current ? "Atualizar ficha" : "Preencher ficha"}</Button>
        </>
      )}
      {previous.length > 0 && (
        <Button variant="link" onPress={() => setShowPrevious(!showPrevious)}>
          {showPrevious ? "Esconder versões anteriores" : "Ver versões anteriores"}
        </Button>
      )}
      {showPrevious && previous.map((version) => <Answers key={version.version} version={version} />)}
    </>
  );
}

function Answers({ version }: { version: HealthRecordVersion }) {
  return (
    <Card>
      {[
        ...QUESTIONS.map(({ name, label }) => ({ label, value: version[name] })),
        { label: "Gestação ou amamentação", value: version.pregnancy && PREGNANCY[version.pregnancy] },
      ].map(({ label, value }) => (
        <View key={label}>
          <Text variant="small" tone="muted">
            {label}
          </Text>
          <Text>{value || "Não perguntado"}</Text>
        </View>
      ))}
      <Text variant="small" tone="muted">
        {[`Salva em ${WHEN.format(new Date(version.recordedAt))}`, version.recordedBy && `por ${version.recordedBy}`]
          .filter(Boolean)
          .join(", ")}
      </Text>
    </Card>
  );
}

function RecordForm({ record: { client, versions }, onClose }: { record: HealthRecord; onClose: () => void }) {
  const queryClient = useQueryClient();
  const current = versions[0];
  const [answers, setAnswers] = useState(() =>
    Object.fromEntries(QUESTIONS.map(({ name }) => [name, current?.[name] ?? ""])),
  );
  const [pregnancy, setPregnancy] = useState<Pregnancy | typeof NOT_ASKED>(current?.pregnancy ?? NOT_ASKED);
  const mutation = useMutation({
    mutationFn: async () => {
      const body = {
        ...answers,
        version: current?.version ?? 0,
        pregnancy: pregnancy === NOT_ASKED ? undefined : pregnancy,
      };
      return (await saveHealthRecord({ path: { clientId: client.id }, body, throwOnError: true })).data;
    },
    onSuccess: (saved) => {
      queryClient.setQueryData(healthRecordQuery(client.id).queryKey, saved);
      onClose();
    },
    // As respostas não ficam na memória depois de salvar.
    gcTime: 0,
  });

  return (
    <>
      <Text variant="title">{client.name}</Text>
      <Text tone="muted">
        Se o cliente disser que não tem, escreva Nenhuma. Um campo vazio aparece como Não perguntado.
      </Text>
      {QUESTIONS.map(({ name, label }) => (
        <Field
          key={name}
          label={label}
          value={answers[name]}
          onChangeText={(text) => setAnswers((previous) => ({ ...previous, [name]: text }))}
          multiline
          maxLength={2000}
          autoComplete="off"
          style={{ minHeight: 84, textAlignVertical: "top" }}
          error={fieldError(mutation.error, name)}
        />
      ))}
      <Text variant="strong">Gestação ou amamentação</Text>
      <Choice
        label="Gestação ou amamentação"
        value={pregnancy}
        onChange={setPregnancy}
        options={[
          { value: NOT_ASKED, label: "Não perguntado" },
          ...Object.entries(PREGNANCY).map(([value, label]) => ({ value: value as Pregnancy, label })),
        ]}
      />
      <FormError error={mutation.error} />
      <Button busy={mutation.isPending} onPress={() => mutation.mutate()}>
        Salvar ficha
      </Button>
      <Button variant="outline" disabled={mutation.isPending} onPress={onClose}>
        Voltar sem salvar
      </Button>
    </>
  );
}
