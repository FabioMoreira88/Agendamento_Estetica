"use client";

import Link from "next/link";
import { NAVIGATION } from "@/components/navigation";
import { PageHeader } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { can } from "@/lib/access";
import { ROLE_LABELS } from "@/lib/labels";

export default function HomePage() {
  const { profile } = useSession();
  const modules = NAVIGATION.filter((item) => item.permission && can(profile, item.permission));
  const unitNames = new Map(profile.units.map((unit) => [unit.id, unit.name]));
  const roles = profile.access.map((grant) => {
    const place = grant.unitId ? unitNames.get(grant.unitId) : undefined;
    return place ? `${ROLE_LABELS[grant.role]} em ${place}` : ROLE_LABELS[grant.role];
  });

  return (
    <>
      <PageHeader title={`Olá, ${profile.name.split(" ")[0]}`} description={roles.join(", ")} />
      {modules.length === 0 ? (
        <p className="max-w-prose">
          Ainda não há funções disponíveis para o seu perfil. Você pode atualizar seus dados em{" "}
          <Link href="/meu-perfil" className="font-medium text-primary underline underline-offset-4">
            Meu perfil
          </Link>
          .
        </p>
      ) : (
        <ul className="divide-y rounded-lg border bg-card">
          {modules.map((item) => (
            <li key={item.href}>
              <Link
                href={item.href}
                className="flex items-center gap-4 p-4 outline-none first:rounded-t-lg hover:bg-accent/60 focus-visible:ring-[3px] focus-visible:ring-ring/50"
              >
                <item.icon className="size-5 shrink-0 text-primary" aria-hidden />
                <span>
                  <span className="block font-medium">{item.label}</span>
                  <span className="block text-sm text-muted-foreground">{item.description}</span>
                </span>
              </Link>
            </li>
          ))}
        </ul>
      )}
    </>
  );
}
