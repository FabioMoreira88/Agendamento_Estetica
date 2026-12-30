import type { UnitSummary } from "@agendamento-estetica/api-client";
import { useQuery } from "@tanstack/react-query";
import { unitsQuery } from "@/lib/booking";
import { upcomingQuery } from "@/lib/own-data";
import { useBookingDraft } from "./booking-draft";
import { useSession } from "./session-provider";

/** A unidade que dá a imagem e a cor às telas, e todas as que a pessoa pode ver. */
export function useCurrentUnit(): { unit: UnitSummary | undefined; units: UnitSummary[]; loading: boolean } {
  const { status, isClient, professional } = useSession();
  const [draft] = useBookingDraft();
  const enabled = status === "in" && isClient;
  const online = useQuery({ ...unitsQuery, enabled });
  const upcoming = useQuery({ ...upcomingQuery, enabled });
  if (status !== "in") return { unit: undefined, units: [], loading: false };
  if (!isClient) return { unit: undefined, units: professional?.units ?? [], loading: false };
  return {
    // Com várias unidades, vale para o cliente a que ele está marcando ou a do próximo horário dele.
    unit: draft.unit?.unit ?? upcoming.data?.[0]?.unit,
    units: (online.data ?? []).map(({ unit }) => unit),
    loading: online.isLoading || upcoming.isLoading,
  };
}
