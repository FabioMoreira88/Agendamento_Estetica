import type { AppointmentStatus } from "@/lib/labels";

/** Só as situações que ocupam a agenda aparecem no calendário. */
export const EVENT_STYLE: Record<AppointmentStatus, string> = {
  PENDING: "border-dashed border-primary bg-card text-foreground",
  CONFIRMED: "border-primary/40 bg-secondary text-secondary-foreground",
  IN_PROGRESS: "border-primary bg-primary text-primary-foreground",
  COMPLETED: "border-border bg-muted text-muted-foreground",
  CANCELLED: "",
  NO_SHOW: "",
};
