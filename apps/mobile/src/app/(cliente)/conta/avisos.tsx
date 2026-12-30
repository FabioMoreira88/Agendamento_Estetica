import { changeMyNoticeSetting } from "@agendamento-estetica/api-client";
import { maskPhone } from "@agendamento-estetica/masks";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { StyleSheet, Switch, View } from "react-native";
import { FormError, Loaded } from "@/components/feedback";
import { PushSetting } from "@/components/push-setting";
import { Screen } from "@/components/screen";
import { Text } from "@/components/text";
import { useTheme } from "@/components/theme-provider";
import { noticeSettingQuery } from "@/lib/own-data";

export default function NoticesScreen() {
  const { colors } = useTheme();
  const queryClient = useQueryClient();
  const setting = useQuery(noticeSettingQuery);
  const mutation = useMutation({
    mutationFn: async (whatsapp: boolean) =>
      (await changeMyNoticeSetting({ body: { whatsapp }, throwOnError: true })).data,
    onSuccess: (updated) => queryClient.setQueryData(noticeSettingQuery.queryKey, updated),
  });

  return (
    <Screen>
      <Text>Avisamos quando um horário é marcado, confirmado, mudado ou cancelado, e lembramos antes do dia.</Text>
      <PushSetting />
      <FormError error={mutation.error} />
      <Loaded query={setting}>
        {({ whatsapp, number }) => (
          <View style={styles.row}>
            <View style={styles.text}>
              <Text variant="strong">Receber pelo WhatsApp</Text>
              <Text variant="small" tone="muted">
                {number
                  ? `No número ${maskPhone(number)}. Desligado, o que não chegar pelo aplicativo vai por e-mail.`
                  : "Para usar, informe seu celular em Seus dados."}
              </Text>
            </View>
            <Switch
              accessibilityLabel="Receber pelo WhatsApp"
              value={mutation.isPending ? mutation.variables : whatsapp}
              disabled={mutation.isPending || (!number && !whatsapp)}
              onValueChange={(value) => mutation.mutate(value)}
              trackColor={{ true: colors.primary, false: colors.input }}
            />
          </View>
        )}
      </Loaded>
    </Screen>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", alignItems: "center", gap: 16 },
  text: { flex: 1 },
});
