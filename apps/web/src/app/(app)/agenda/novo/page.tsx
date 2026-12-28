"use client";

import { useRouter, useSearchParams } from "next/navigation";
import { Suspense } from "react";
import { BackLink } from "@/components/back-link";
import { PageHeader, RequirePermission } from "@/components/page";
import { readBookingLink } from "@/lib/appointments";
import { AppointmentForm } from "../appointment-form";

export default function NewAppointmentPage() {
  return (
    <RequirePermission permission="appointment:manage">
      <BackLink href="/agenda">Agenda</BackLink>
      <PageHeader title="Novo agendamento" />
      <Suspense>
        <NewAppointment />
      </Suspense>
    </RequirePermission>
  );
}

function NewAppointment() {
  const router = useRouter();
  const link = readBookingLink(useSearchParams());
  return <AppointmentForm link={link} onSaved={({ id }) => router.replace(`/agenda/${id}`)} />;
}
