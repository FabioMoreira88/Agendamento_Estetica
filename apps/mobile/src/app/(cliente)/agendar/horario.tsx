import { Redirect, useRouter } from "expo-router";
import { useBookingDraft } from "@/components/booking-draft";
import { Screen } from "@/components/screen";
import { TimePicker } from "@/components/time-picker";

export default function TimeScreen() {
  const router = useRouter();
  const [draft, setDraft] = useBookingDraft();
  if (!draft.unit) return <Redirect href="/agendar" />;
  return (
    <Screen>
      <TimePicker
        unit={draft.unit}
        services={draft.services}
        onPick={(slot) => {
          setDraft({ ...draft, slot });
          router.push("/agendar/confirmar");
        }}
      />
    </Screen>
  );
}
