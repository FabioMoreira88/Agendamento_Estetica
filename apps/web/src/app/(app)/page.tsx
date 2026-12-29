"use client";

import Link from "next/link";
import { TONE_CLASSES, TONE_TEXT, visibleSections } from "@/components/navigation";
import { PageHeader } from "@/components/page";
import { SectionArt } from "@/components/section-art";
import { useSession } from "@/components/session-provider";
import { ROLE_LABELS } from "@/lib/labels";
import { cn } from "@/lib/utils";

export default function HomePage() {
  const { profile } = useSession();
  const sections = visibleSections(profile);
  const unitNames = new Map(profile.units.map((unit) => [unit.id, unit.name]));
  const roles = profile.access.map((grant) => {
    const place = grant.unitId ? unitNames.get(grant.unitId) : undefined;
    return place ? `${ROLE_LABELS[grant.role]} em ${place}` : ROLE_LABELS[grant.role];
  });

  return (
    <>
      <PageHeader title={`Olá, ${profile.name.split(" ")[0]}`} description={roles.join(", ")} />
      {sections.length === 0 ? (
        <p className="max-w-prose">
          Ainda não há funções disponíveis para o seu perfil. Você pode atualizar seus dados em{" "}
          <Link href="/meu-perfil" className="font-medium text-primary underline underline-offset-4">
            Meu perfil
          </Link>
          .
        </p>
      ) : (
        <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
          {sections.map((section) => (
            <section key={section.label} aria-label={section.label} className="overflow-hidden rounded-xl border bg-card">
              <div className={cn("flex items-end justify-between gap-2 pl-5", TONE_CLASSES[section.tone])}>
                <h2 className="pb-4 text-lg font-semibold">{section.label}</h2>
                <SectionArt name={section.tone} className="h-28" />
              </div>
              <ul className="p-2">
                {section.items.map((item) => (
                  <li key={item.href}>
                    <Link
                      href={item.href}
                      title={item.description}
                      className="flex min-h-11 items-center gap-3 rounded-lg px-3 py-2 font-medium outline-none hover:bg-accent focus-visible:ring-[3px] focus-visible:ring-ring/50"
                    >
                      <item.icon className={cn("size-5 shrink-0", TONE_TEXT[section.tone])} aria-hidden />
                      {item.label}
                    </Link>
                  </li>
                ))}
              </ul>
            </section>
          ))}
        </div>
      )}
    </>
  );
}
