import { acceptTerm, revokeMyConsent, type OwnConsent } from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { Button } from "@/components/button";
import { Badge, Card } from "@/components/card";
import { Confirm } from "@/components/confirm";
import { FormError, Loaded } from "@/components/feedback";
import { Screen } from "@/components/screen";
import { Text } from "@/components/text";
import { consentsQuery } from "@/lib/own-data";

const TITLES: Record<OwnConsent["term"]["type"], string> = {
  DATA_USE: "Uso de dados pessoais",
  HEALTH_DATA: "Dados de saúde",
  IMAGE_USE: "Uso de imagem",
  MARKETING: "Mensagens de divulgação",
};

export default function TermsScreen() {
  const consents = useQuery(consentsQuery);
  return (
    <Screen onRefresh={() => consents.refetch()} refreshing={consents.isRefetching}>
      <Loaded query={consents}>
        {(list) =>
          list.length === 0 ? (
            <Text tone="muted">O estabelecimento ainda não publicou termos.</Text>
          ) : (
            list.map((consent) => <TermCard key={consent.term.id} consent={consent} />)
          )
        }
      </Loaded>
    </Screen>
  );
}

function TermCard({ consent: { term, consentId, outdated } }: { consent: OwnConsent }) {
  const queryClient = useQueryClient();
  const [open, setOpen] = useState(false);
  const [asking, setAsking] = useState(false);
  const accepted = !!consentId && !outdated;
  const refresh = () => queryClient.invalidateQueries({ queryKey: consentsQuery.queryKey });
  const accept = useMutation({
    mutationFn: () => acceptTerm({ body: { termId: term.id }, throwOnError: true }),
    onSuccess: refresh,
  });
  const revoke = useMutation({
    mutationFn: () => revokeMyConsent({ path: { consentId: consentId! }, throwOnError: true }),
    onSuccess: async () => {
      await refresh();
      setAsking(false);
    },
  });

  return (
    <Card>
      <Badge tone={accepted ? "good" : "neutral"}>
        {accepted ? "Aceito" : outdated ? "Há uma versão nova" : "Não aceito"}
      </Badge>
      <Text variant="heading">{TITLES[term.type]}</Text>
      {open && <Text>{term.body}</Text>}
      <FormError error={accept.error} />
      {open && !accepted && (
        <Button busy={accept.isPending} onPress={() => accept.mutate()}>
          Li e aceito
        </Button>
      )}
      {open && consentId && (
        <Button variant="outline" onPress={() => setAsking(true)}>
          Retirar meu aceite
        </Button>
      )}
      <Button variant="link" onPress={() => setOpen(!open)}>
        {open ? "Fechar" : "Ler o termo"}
      </Button>
      <Confirm
        open={asking}
        title="Retirar o aceite?"
        message="O estabelecimento será informado de que você não concorda mais com este termo."
        action="Retirar aceite"
        busy={revoke.isPending}
        error={revoke.error}
        onConfirm={() => revoke.mutate()}
        onClose={() => setAsking(false)}
      />
    </Card>
  );
}
