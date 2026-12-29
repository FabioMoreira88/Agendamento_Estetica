import { updateProfile } from "@agendamento-estetica/api-client";
import { maskPhone } from "@agendamento-estetica/masks";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { Button } from "@/components/button";
import { FormError, Notice } from "@/components/feedback";
import { Field } from "@/components/field";
import { Screen } from "@/components/screen";
import { PROFILE_KEY, useSession } from "@/components/session-provider";
import { fieldError } from "@/lib/problem";

export default function DetailsScreen() {
  const { profile } = useSession();
  const queryClient = useQueryClient();
  const [name, setName] = useState(profile?.name ?? "");
  const [phone, setPhone] = useState(maskPhone(profile?.phone ?? ""));
  const mutation = useMutation({
    mutationFn: async () => {
      const body = { version: profile!.version, name: name.trim(), phone: phone.trim() };
      return (await updateProfile({ body, throwOnError: true })).data;
    },
    onSuccess: (updated) => queryClient.setQueryData(PROFILE_KEY, updated),
    onError: () => queryClient.invalidateQueries({ queryKey: PROFILE_KEY }),
  });

  return (
    <Screen>
      <FormError error={mutation.error} />
      <Field
        label="Nome completo"
        value={name}
        onChangeText={setName}
        autoComplete="name"
        maxLength={120}
        error={fieldError(mutation.error, "name")}
      />
      <Field
        label="Celular com DDD"
        value={phone}
        onChangeText={(text) => setPhone(maskPhone(text))}
        keyboardType="phone-pad"
        autoComplete="tel"
        maxLength={20}
        error={fieldError(mutation.error, "phone")}
      />
      <Field label="E-mail" value={profile?.email} editable={false} hint="Para trocar o e-mail, fale com o estabelecimento." />
      {mutation.isSuccess && <Notice>Dados salvos.</Notice>}
      <Button disabled={!name.trim()} busy={mutation.isPending} onPress={() => mutation.mutate()}>
        Salvar
      </Button>
    </Screen>
  );
}
