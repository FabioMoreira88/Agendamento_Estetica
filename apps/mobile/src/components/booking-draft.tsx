import type { AvailableSlot, OnlineService, OnlineUnit } from "@agendamento-estetica/api-client";
import { createContext, use, useState, type ReactNode } from "react";

/** O que já foi escolhido entre uma tela e outra do agendamento. */
export type BookingDraft = { unit?: OnlineUnit; services: OnlineService[]; slot?: AvailableSlot };

export const EMPTY_DRAFT: BookingDraft = { services: [] };

const DraftContext = createContext<[BookingDraft, (draft: BookingDraft) => void]>([EMPTY_DRAFT, () => {}]);

export const useBookingDraft = () => use(DraftContext);

export function BookingDraftProvider({ children }: { children: ReactNode }) {
  const [draft, setDraft] = useState(EMPTY_DRAFT);
  return <DraftContext value={[draft, setDraft]}>{children}</DraftContext>;
}
