"use client";

import { ChevronDown, House, Menu } from "lucide-react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { useId, useState } from "react";
import { isCurrent, TONE_CLASSES, TONE_TEXT, visibleSections, type NavigationSection } from "@/components/navigation";
import { SectionArt } from "@/components/section-art";
import { useSession } from "@/components/session-provider";
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from "@/components/ui/dropdown-menu";
import { Sheet, SheetContent, SheetHeader, SheetTitle, SheetTrigger } from "@/components/ui/sheet";
import { cn } from "@/lib/utils";

const FOCUS = "outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50";

/** No computador: uma barra estreita, em que cada divisão abre um painel com as suas páginas. */
export function SideMenu() {
  const pathname = usePathname();
  const { profile } = useSession();
  return (
    <nav aria-label="Principal">
      <ul className="flex flex-col gap-1">
        <li>
          <Link
            href="/"
            aria-current={pathname === "/" ? "page" : undefined}
            className={cn(RAIL_ITEM, FOCUS, pathname === "/" && "bg-secondary text-secondary-foreground")}
          >
            <span className="flex size-10 items-center justify-center rounded-lg bg-muted text-muted-foreground">
              <House className="size-5" aria-hidden />
            </span>
            Início
          </Link>
        </li>
        {visibleSections(profile).map((section) => (
          <li key={section.label}>
            <SectionPanel section={section} />
          </li>
        ))}
      </ul>
    </nav>
  );
}

const RAIL_ITEM = "flex w-full flex-col items-center gap-1 rounded-lg px-1 py-2 text-center text-xs font-medium hover:bg-accent";

function SectionPanel({ section }: { section: NavigationSection }) {
  const pathname = usePathname();
  const current = section.items.some((item) => isCurrent(pathname, item.href));
  return (
    <DropdownMenu>
      <DropdownMenuTrigger
        className={cn(RAIL_ITEM, FOCUS, "data-[state=open]:bg-accent", current && "bg-secondary text-secondary-foreground")}
      >
        <span className={cn("flex size-10 items-center justify-center rounded-lg", TONE_CLASSES[section.tone])}>
          <section.icon className="size-5" aria-hidden />
        </span>
        {section.label}
      </DropdownMenuTrigger>
      <DropdownMenuContent side="right" align="start" sideOffset={12} className="w-72 rounded-xl p-0">
        <div className={cn("flex items-end justify-between pl-4", TONE_CLASSES[section.tone])}>
          <span className="pb-3 text-base font-semibold">{section.label}</span>
          <SectionArt name={section.tone} className="h-22" />
        </div>
        <div className="p-2">
          {section.items.map((item) => {
            const active = isCurrent(pathname, item.href);
            return (
              <DropdownMenuItem
                key={item.href}
                asChild
                className={cn("gap-3 py-2.5 text-[0.9375rem]", active && "bg-secondary font-medium text-secondary-foreground")}
              >
                <Link href={item.href} aria-current={active ? "page" : undefined}>
                  <item.icon className={TONE_TEXT[section.tone]} /> {item.label}
                </Link>
              </DropdownMenuItem>
            );
          })}
        </div>
      </DropdownMenuContent>
    </DropdownMenu>
  );
}

/** No celular, dentro de Menu. Uma divisão aberta por vez: a da página atual ou, no início, a primeira. */
function SheetMenu({ onNavigate }: { onNavigate: () => void }) {
  const pathname = usePathname();
  const { profile } = useSession();
  const sections = visibleSections(profile);
  const currentSection = sections.find(({ items }) => items.some((item) => isCurrent(pathname, item.href)));
  const [chosen, setChosen] = useState<{ pathname: string; label: string | undefined }>();
  // Ao mudar de página, volta a valer a divisão dela.
  const opened = chosen?.pathname === pathname ? chosen.label : (currentSection ?? sections[0])?.label;

  return (
    <nav aria-label="Principal">
      <ul className="flex flex-col gap-1">
        <li>
          <Link
            href="/"
            onClick={onNavigate}
            aria-current={pathname === "/" ? "page" : undefined}
            className={cn(
              "flex items-center gap-3 rounded-lg px-2 py-1.5 text-sm font-medium hover:bg-accent",
              FOCUS,
              pathname === "/" && "bg-secondary text-secondary-foreground",
            )}
          >
            <span className="flex size-8 items-center justify-center rounded-lg bg-muted text-muted-foreground">
              <House className="size-4.5" aria-hidden />
            </span>
            Início
          </Link>
        </li>
        {sections.map((section) => (
          <Section
            key={section.label}
            section={section}
            open={section.label === opened}
            onToggle={() =>
              setChosen({ pathname, label: section.label === opened ? undefined : section.label })
            }
            onNavigate={onNavigate}
          />
        ))}
      </ul>
    </nav>
  );
}

function Section({
  section,
  open,
  onToggle,
  onNavigate,
}: {
  section: NavigationSection;
  open: boolean;
  onToggle: () => void;
  onNavigate: () => void;
}) {
  const pathname = usePathname();
  const id = useId();
  return (
    <li>
      <button
        type="button"
        aria-expanded={open}
        aria-controls={id}
        onClick={onToggle}
        className={cn("flex w-full items-center gap-3 rounded-lg px-2 py-1.5 text-left text-sm font-medium hover:bg-accent", FOCUS)}
      >
        <span className={cn("flex size-8 shrink-0 items-center justify-center rounded-lg", TONE_CLASSES[section.tone])}>
          <section.icon className="size-4.5" aria-hidden />
        </span>
        <span className="flex-1">{section.label}</span>
        <ChevronDown
          className={cn("size-4 text-muted-foreground transition-transform motion-reduce:transition-none", open && "rotate-180")}
          aria-hidden
        />
      </button>
      <ul id={id} hidden={!open} className="my-1 ml-6 border-l pl-3">
        {section.items.map((item) => {
          const current = isCurrent(pathname, item.href);
          return (
            <li key={item.href}>
              <Link
                href={item.href}
                onClick={onNavigate}
                aria-current={current ? "page" : undefined}
                className={cn(
                  "flex items-center gap-2.5 rounded-md px-2.5 py-2 text-sm hover:bg-accent",
                  FOCUS,
                  current ? "bg-secondary font-medium text-secondary-foreground" : "text-muted-foreground",
                )}
              >
                <item.icon className="size-4 shrink-0" aria-hidden />
                {item.label}
              </Link>
            </li>
          );
        })}
      </ul>
    </li>
  );
}

/** O que mais se abre no celular. O resto fica em Menu. */
const SHORTCUTS = [
  { href: "/agenda", label: "Agenda" },
  { href: "/clientes", label: "Clientes" },
  { href: "/contas", label: "Contas" },
];

const TAB = "flex h-16 w-full flex-col items-center justify-center gap-1 text-xs font-medium";

function TabIcon({ icon: Icon, current }: { icon: NavigationSection["icon"]; current: boolean }) {
  return (
    <span className={cn("rounded-full px-4 py-1", current && "bg-secondary")}>
      <Icon className="size-5" aria-hidden />
    </span>
  );
}

/** Em telas pequenas, fica ao alcance do polegar e substitui o menu lateral. */
export function BottomBar() {
  const pathname = usePathname();
  const { profile } = useSession();
  const [open, setOpen] = useState(false);
  const items = visibleSections(profile).flatMap((section) => section.items);
  const shortcuts = SHORTCUTS.flatMap(({ href, label }) => {
    const item = items.find((candidate) => candidate.href === href);
    return item ? [{ href, label, icon: item.icon }] : [];
  });

  return (
    <nav
      aria-label="Atalhos"
      className="fixed inset-x-0 bottom-0 z-30 border-t bg-background pb-[env(safe-area-inset-bottom)] lg:hidden print:hidden"
    >
      <ul className="mx-auto grid max-w-lg auto-cols-fr grid-flow-col">
        {[{ href: "/", label: "Início", icon: House }, ...shortcuts].map(({ href, label, icon }) => {
          const current = href === "/" ? pathname === "/" : isCurrent(pathname, href);
          return (
            <li key={href}>
              <Link
                href={href}
                aria-current={current ? "page" : undefined}
                className={cn(TAB, FOCUS, current ? "text-primary" : "text-muted-foreground")}
              >
                <TabIcon icon={icon} current={current} />
                {label}
              </Link>
            </li>
          );
        })}
        <li>
          <Sheet open={open} onOpenChange={setOpen}>
            <SheetTrigger className={cn(TAB, FOCUS, "text-muted-foreground")}>
              <TabIcon icon={Menu} current={open} />
              Menu
            </SheetTrigger>
            <SheetContent side="left" className="w-72" aria-describedby={undefined}>
              <SheetHeader>
                <SheetTitle className="text-primary">Agendamento Estética</SheetTitle>
              </SheetHeader>
              <div className="min-h-0 overflow-y-auto px-3 pt-1 pb-4">
                <SheetMenu onNavigate={() => setOpen(false)} />
              </div>
            </SheetContent>
          </Sheet>
        </li>
      </ul>
    </nav>
  );
}

