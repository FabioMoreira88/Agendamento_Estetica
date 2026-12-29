"use client";

import { LogOut, Menu, Moon, Sun, UserRound } from "lucide-react";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useState } from "react";
import { toast } from "sonner";
import { NAVIGATION } from "@/components/navigation";
import { useSession } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { Sheet, SheetContent, SheetHeader, SheetTitle, SheetTrigger } from "@/components/ui/sheet";
import { BackgroundImage, HeaderImage } from "@/components/unit-image";
import { can, hasEveryUnit } from "@/lib/access";
import { toProblem } from "@/lib/problem";
import { endSession } from "@/lib/session";
import { setTheme, useTheme } from "@/lib/theme";
import { cn } from "@/lib/utils";

export function AppShell({ children }: { children: React.ReactNode }) {
  const [menuOpen, setMenuOpen] = useState(false);

  return (
    <div className="min-h-dvh lg:grid lg:grid-cols-[15rem_1fr] print:block">
      <a
        href="#conteudo"
        className="sr-only z-50 rounded-md bg-primary px-4 py-2 text-primary-foreground focus:not-sr-only focus:fixed focus:top-2 focus:left-2"
      >
        Ir para o conteúdo
      </a>
      <aside className="sticky top-0 hidden h-dvh flex-col gap-6 overflow-y-auto border-r bg-background px-3 py-5 lg:flex print:hidden">
        <p className="px-3 text-base font-semibold text-primary">Agendamento Estética</p>
        <MainMenu />
      </aside>
      <div className="flex min-w-0 flex-col">
        <header className="sticky top-0 z-30 flex h-14 items-center gap-2 border-b bg-background px-4 sm:px-6 print:hidden">
          <Sheet open={menuOpen} onOpenChange={setMenuOpen}>
            <SheetTrigger asChild>
              <Button variant="ghost" size="icon" className="-ml-2 lg:hidden" aria-label="Abrir menu">
                <Menu />
              </Button>
            </SheetTrigger>
            <SheetContent side="left" className="w-72" aria-describedby={undefined}>
              <SheetHeader>
                <SheetTitle className="text-primary">Agendamento Estética</SheetTitle>
              </SheetHeader>
              <div className="min-h-0 overflow-y-auto px-3 pt-1 pb-4">
                <MainMenu onNavigate={() => setMenuOpen(false)} />
              </div>
            </SheetContent>
          </Sheet>
          <HeaderImage />
          <UnitSwitcher />
          <div className="ml-auto">
            <UserMenu />
          </div>
        </header>
        <BackgroundImage />
        <main id="conteudo" tabIndex={-1} className="relative mx-auto w-full max-w-6xl flex-1 px-4 py-6 outline-none sm:px-6 sm:py-8">
          {children}
        </main>
      </div>
    </div>
  );
}

function MainMenu({ onNavigate }: { onNavigate?: () => void }) {
  const pathname = usePathname();
  const { profile } = useSession();

  return (
    <nav aria-label="Principal">
      <ul className="flex flex-col gap-1">
        {NAVIGATION.filter((item) => !item.permission || can(profile, item.permission)).map((item) => {
          const current = pathname === item.href || (item.href !== "/" && pathname.startsWith(`${item.href}/`));
          return (
            <li key={item.href}>
              <Link
                href={item.href}
                onClick={onNavigate}
                aria-current={current ? "page" : undefined}
                className={cn(
                  "flex items-center gap-3 rounded-md px-3 py-2 text-sm font-medium outline-none hover:bg-accent focus-visible:ring-[3px] focus-visible:ring-ring/50",
                  current ? "bg-secondary text-secondary-foreground" : "text-muted-foreground",
                )}
              >
                <item.icon className="size-4" aria-hidden />
                {item.label}
              </Link>
            </li>
          );
        })}
      </ul>
    </nav>
  );
}

const EVERY_UNIT = "todas";

function UnitSwitcher() {
  const { profile, unit, selectUnit } = useSession();
  if (profile.units.length === 0) return null;
  if (profile.units.length === 1 && !hasEveryUnit(profile)) {
    return <p className="truncate text-sm font-medium">{unit?.name}</p>;
  }
  return (
    <Select
      value={unit?.id ?? EVERY_UNIT}
      onValueChange={(value) => selectUnit(value === EVERY_UNIT ? undefined : value)}
    >
      <SelectTrigger aria-label="Unidade" className="max-w-[55vw] min-w-0 sm:max-w-64">
        <SelectValue />
      </SelectTrigger>
      <SelectContent>
        <SelectItem value={EVERY_UNIT}>{hasEveryUnit(profile) ? "Todas as unidades" : "Minhas unidades"}</SelectItem>
        {profile.units.map((option) => (
          <SelectItem key={option.id} value={option.id}>
            {option.name}
          </SelectItem>
        ))}
      </SelectContent>
    </Select>
  );
}

function UserMenu() {
  const router = useRouter();
  const { profile } = useSession();
  const dark = useTheme() === "escuro";

  async function leave() {
    try {
      await endSession();
      router.replace("/entrar");
    } catch (error) {
      toast.error(toProblem(error).detail);
    }
  }

  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <Button variant="ghost" className="max-w-48">
          <UserRound aria-hidden />
          <span className="truncate max-sm:sr-only">{profile.name}</span>
        </Button>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end" className="w-56">
        <DropdownMenuLabel>
          <span className="block truncate">{profile.name}</span>
          <span className="block truncate font-normal text-muted-foreground">{profile.email}</span>
        </DropdownMenuLabel>
        <DropdownMenuSeparator />
        <DropdownMenuItem asChild>
          <Link href="/meu-perfil">
            <UserRound /> Meu perfil
          </Link>
        </DropdownMenuItem>
        <DropdownMenuItem onSelect={() => setTheme(dark ? "claro" : "escuro")}>
          {dark ? <Sun /> : <Moon />} {dark ? "Usar tema claro" : "Usar tema escuro"}
        </DropdownMenuItem>
        <DropdownMenuItem onSelect={leave}>
          <LogOut /> Sair
        </DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenu>
  );
}
