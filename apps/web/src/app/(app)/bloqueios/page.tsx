"use client";

import { PageHeader, RequirePermission } from "@/components/page";
import { ScheduleBlocks } from "@/components/schedule-blocks";

export default function BlocksPage() {
  return (
    <RequirePermission permission="professional:read">
      <PageHeader
        title="Folgas e bloqueios"
        description="Um bloqueio fecha a agenda de uma pessoa ou da unidade inteira. O almoço e outros intervalos fixos ficam nos horários de trabalho."
      />
      <ScheduleBlocks />
    </RequirePermission>
  );
}
