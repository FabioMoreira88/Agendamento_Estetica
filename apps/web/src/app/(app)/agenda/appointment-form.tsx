"use client";

import {
  createAppointment,
  searchAvailability,
  updateAppointment,
  type Appointment,
  type AvailableSlot,
} from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Plus, X } from "lucide-react";
import { useState } from "react";
import { toast } from "sonner";
import { ClientPicker } from "@/components/client-picker";
import { FormError, SelectField, text, TextAreaField, TextField } from "@/components/form";
import { LoadError } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { can, canInUnit } from "@/lib/access";
import { parseDate, slotsByPeriod, todayIn, type BookingLink } from "@/lib/appointments";
import { activeServicesQuery, ANY_PROFESSIONAL, professionalsInUnitQuery } from "@/lib/booking";
import { formatDuration, formatLongDate, formatTime } from "@/lib/format";
import { toProblem } from "@/lib/problem";
import { ClientDialog } from "../clientes/client-dialog";

type Item = { key: number; serviceId: string; professionalId: string };

/** Marca um novo atendimento ou, com um agendamento, muda o horário e os serviços dele. */
export function AppointmentForm({
  appointment,
  link = {},
  onSaved,
}: {
  appointment?: Appointment;
  link?: BookingLink;
  onSaved: (appointment: Appointment) => void;
}) {
  const { profile, unit } = useSession();
  const queryClient = useQueryClient();
  const units = appointment
    ? [appointment.unit]
    : profile.units.filter(({ id, active }) => active && canInUnit(profile, "appointment:manage", id));
  const preferred = units.find(({ id }) => id === link.unitId) ?? units.find(({ id }) => id === unit?.id);
  const [unitId, setUnitId] = useState((preferred ?? units[0])?.id ?? "");
  const today = todayIn(units.find(({ id }) => id === unitId)?.timeZone);

  const initialStart = appointment?.startsAt ?? link.startsAt;
  const initialDate = parseDate(initialStart?.slice(0, 10) ?? null);
  const [clientId, setClientId] = useState(appointment?.client.id ?? link.clientId);
  const [items, setItems] = useState<Item[]>(
    appointment
      ? appointment.items.map(({ service, professional }, key) => ({
          key,
          serviceId: service.id,
          professionalId: professional.id,
        }))
      : [{ key: 0, serviceId: link.serviceId ?? "", professionalId: link.professionalId ?? ANY_PROFESSIONAL }],
  );
  const [date, setDate] = useState(initialDate && initialDate >= today ? initialDate : today);
  const [startsAt, setStartsAt] = useState(initialStart);
  const [creatingClient, setCreatingClient] = useState(false);

  const services = useQuery(activeServicesQuery);
  const professionals = useQuery(professionalsInUnitQuery(unitId));
  const search = {
    unitId,
    date,
    appointmentId: appointment?.id,
    items: items.map(({ serviceId, professionalId }) => ({
      serviceId,
      professionalId: professionalId === ANY_PROFESSIONAL ? undefined : professionalId,
    })),
  };
  const ready = !!unitId && !!date && items.every(({ serviceId }) => serviceId);
  const slots = useQuery({
    queryKey: ["availability", search],
    queryFn: async ({ signal }) => (await searchAvailability({ body: search, signal, throwOnError: true })).data,
    enabled: ready,
    staleTime: 0,
  });
  const slot = slots.data?.find((option) => option.startsAt === startsAt);

  const mutation = useMutation({
    mutationFn: async ({ chosen, notes, allowClientOverlap }: Save) => {
      const body = {
        startsAt: chosen.startsAt,
        items: items.map(({ serviceId }, index) => ({
          serviceId,
          professionalId: chosen.professionals[index]!.id,
        })),
        allowClientOverlap,
      };
      const { data } = appointment
        ? await updateAppointment({
            path: { id: appointment.id },
            body: { ...body, version: appointment.version },
            throwOnError: true,
          })
        : await createAppointment({
            body: {
              ...body,
              unitId,
              clientId: clientId!,
              notes: notes || undefined,
              waitlistEntryId: clientId === link.clientId ? link.waitlistEntryId : undefined,
            },
            throwOnError: true,
          });
      return data;
    },
    onSuccess: (saved) => {
      toast.success(appointment ? "Atendimento remarcado" : "Atendimento agendado");
      onSaved(saved);
    },
    onSettled: () => {
      for (const key of ["appointments", "availability", "waitlist"]) {
        void queryClient.invalidateQueries({ queryKey: [key] });
      }
    },
  });
  const clientBusy = mutation.isError && toProblem(mutation.error).code === "CLIENT_BUSY";
  /** Qualquer mudança depois de um aviso pede uma nova conferência. */
  const change = (apply: () => void) => {
    apply();
    if (mutation.isError) mutation.reset();
  };
  const changeItem = (key: number, value: Partial<Item>) =>
    change(() => setItems(items.map((item) => (item.key === key ? { ...item, ...value } : item))));

  const serviceOptions = (services.data ?? []).map(({ id, name, durationMinutes }) => ({
    value: id,
    label: `${name}, ${formatDuration(durationMinutes)}`,
  }));
  // Um serviço desativado depois da marcação continua valendo para ela.
  for (const { service } of appointment?.items ?? []) {
    if (services.data && !serviceOptions.some(({ value }) => value === service.id)) {
      serviceOptions.push({ value: service.id, label: service.name });
    }
  }

  if (units.length === 0) {
    return <p className="rounded-lg border bg-card p-6">Não há unidade ativa em que você possa agendar.</p>;
  }
  if (services.isError || professionals.isError) {
    const failed = services.isError ? services : professionals;
    return <LoadError error={failed.error} onRetry={() => failed.refetch()} />;
  }
  if (!services.data || !professionals.data) return <Skeleton className="h-96 w-full" />;

  /** Antes de escolher o serviço, qualquer pessoa da unidade pode ser escolhida. */
  const professionalsFor = (serviceId: string) =>
    professionals.data.filter((option) => !serviceId || option.services.some(({ id }) => id === serviceId));

  return (
    <>
      <form
        method="post"
        autoComplete="off"
        className="grid grid-cols-1 items-start gap-6 lg:grid-cols-2"
        onSubmit={(event) => {
          event.preventDefault();
          if (!slot || !clientId) return;
          const notes = text(new FormData(event.currentTarget), "notes");
          mutation.mutate({ chosen: slot, notes, allowClientOverlap: clientBusy });
        }}
      >
        <div className="grid grid-cols-1 gap-5 rounded-lg border bg-card p-6">
          {units.length > 1 && (
            <SelectField
              label="Unidade"
              name="unitId"
              defaultValue={unitId}
              onValueChange={(id) =>
                change(() => {
                  setUnitId(id);
                  setItems(items.map((item) => ({ ...item, professionalId: ANY_PROFESSIONAL })));
                })
              }
              options={units.map(({ id, name }) => ({ value: id, label: name }))}
            />
          )}
          {!appointment && (
            <ClientPicker clientId={clientId} onChange={(id) => change(() => setClientId(id))}>
              {can(profile, "client:manage") && (
                <Button type="button" variant="outline" onClick={() => setCreatingClient(true)}>
                  <Plus /> Novo cliente
                </Button>
              )}
            </ClientPicker>
          )}
          <fieldset className="grid grid-cols-1 gap-3">
            <legend className="mb-1.5 text-sm font-medium">Serviços, na ordem em que serão feitos</legend>
            {items.map(({ key, serviceId, professionalId }, index) => {
              const able = professionalsFor(serviceId);
              return (
                <div key={key} className="flex items-end gap-2 rounded-md border p-3">
                  <div className="grid min-w-0 grow grid-cols-1 gap-3 sm:grid-cols-2">
                    <SelectField
                      className="min-w-0"
                      label={`Serviço ${index + 1}`}
                      name={`service-${key}`}
                      placeholder="Escolha"
                      defaultValue={serviceId}
                      onValueChange={(id) => changeItem(key, {
                          serviceId: id,
                          professionalId: professionalsFor(id).some((option) => option.id === professionalId)
                            ? professionalId
                            : ANY_PROFESSIONAL,
                        })}
                      options={serviceOptions}
                    />
                    <SelectField
                      key={`${unitId}-${serviceId}`}
                      className="min-w-0"
                      label={`Profissional ${index + 1}`}
                      name={`professional-${key}`}
                      defaultValue={professionalId}
                      onValueChange={(id) => changeItem(key, { professionalId: id })}
                      options={[
                        { value: ANY_PROFESSIONAL, label: "Qualquer profissional" },
                        ...able.map(({ id, name }) => ({ value: id, label: name })),
                      ]}
                    />
                  </div>
                  {items.length > 1 && (
                    <Button
                      type="button"
                      variant="ghost"
                      size="icon"
                      aria-label={`Remover serviço ${index + 1}`}
                      onClick={() => change(() => setItems(items.filter((item) => item.key !== key)))}
                    >
                      <X />
                    </Button>
                  )}
                </div>
              );
            })}
            {items.length < 10 && (
              <Button
                type="button"
                variant="outline"
                size="sm"
                className="justify-self-start"
                onClick={() =>
                  change(() =>
                    setItems([
                      ...items,
                      {
                        key: Math.max(...items.map((item) => item.key)) + 1,
                        serviceId: "",
                        professionalId: ANY_PROFESSIONAL,
                      },
                    ]),
                  )
                }
              >
                <Plus /> Outro serviço
              </Button>
            )}
          </fieldset>
          {!appointment && (
            <TextAreaField
              label="Observações"
              name="notes"
              hint="Opcional. A equipe vê, então não escreva dados de saúde."
              maxLength={1000}
              error={mutation.error}
            />
          )}
        </div>

        <div className="grid grid-cols-1 gap-5 rounded-lg border bg-card p-6">
          <TextField
            label="Dia"
            name="date"
            type="date"
            className="max-w-48"
            min={today}
            required
            value={date}
            onChange={(event) => change(() => setDate(event.target.value))}
          />
          {!ready ? (
            <p className="text-sm text-muted-foreground">Escolha os serviços e o dia para ver os horários livres.</p>
          ) : slots.isError ? (
            <FormError error={slots.error} />
          ) : !slots.data ? (
            <Skeleton className="h-32 w-full" />
          ) : slots.data.length === 0 ? (
            <p className="text-sm text-muted-foreground">
              Nenhum horário livre neste dia. Tente outro dia ou outro profissional, ou use a lista de espera.
            </p>
          ) : (
            slotsByPeriod(slots.data).map((period) => (
              <div key={period.label} role="group" aria-label={period.label}>
                <p className="mb-2 text-sm font-medium">{period.label}</p>
                <div className="flex flex-wrap gap-2">
                  {period.slots.map((option) => (
                    <Button
                      key={option.startsAt}
                      type="button"
                      size="sm"
                      className="tabular-nums"
                      variant={option === slot ? "default" : "outline"}
                      aria-pressed={option === slot}
                      onClick={() => change(() => setStartsAt(option.startsAt))}
                    >
                      {formatTime(option.startsAt)}
                    </Button>
                  ))}
                </div>
              </div>
            ))
          )}
          {slot && (
            <div className="rounded-md bg-secondary p-4 text-sm text-secondary-foreground">
              <p className="font-medium">
                {formatLongDate(date)}, {formatTime(slot.startsAt)} às {formatTime(slot.endsAt)}
              </p>
              <ul>
                {items.map(({ key, serviceId }, index) => (
                  <li key={key}>
                    {services.data.find(({ id }) => id === serviceId)?.name ??
                      appointment?.items.find(({ service }) => service.id === serviceId)?.service.name}{" "}
                    com {slot.professionals[index]?.name}
                  </li>
                ))}
              </ul>
            </div>
          )}
          {mutation.isError && (
            <div>
              <FormError error={mutation.error} />
              {clientBusy && (
                <p className="mt-2 text-sm text-muted-foreground">
                  Se os dois atendimentos podem acontecer juntos, confirme mesmo assim.
                </p>
              )}
            </div>
          )}
          <Button type="submit" disabled={!slot || !clientId || mutation.isPending}>
            {clientBusy ? "Confirmar mesmo assim" : appointment ? "Remarcar" : "Agendar"}
          </Button>
        </div>
      </form>
      {/* Fora do formulário, porque o envio de um formulário interno também dispararia o de fora. */}
      {creatingClient && (
        <ClientDialog
          onClose={() => setCreatingClient(false)}
          onSaved={({ id }) => {
            setClientId(id);
            setCreatingClient(false);
          }}
        />
      )}
    </>
  );
}

type Save = { chosen: AvailableSlot; notes: string; allowClientOverlap: boolean };
