"use client";

import { LogOut, Moon, Sun, UserRound } from "lucide-react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { toast } from "sonner";
import { BottomBar, SideMenu } from "@/components/main-menu";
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
import { BackgroundImage, HeaderImage } from "@/components/unit-image";
import { hasEveryUnit } from "@/lib/access";
import { toProblem } from "@/lib/problem";
import { endSession } from "@/lib/session";
import { setTheme, useTheme } from "@/lib/theme";

export function AppShell({ children }: { children: React.ReactNode }) {
  return (
    <div className="min-h-dvh lg:grid lg:grid-cols-[7rem_1fr] print:block">
      <a
        href="#conteudo"
        className="sr-only z-50 rounded-md bg-primary px-4 py-2 text-primary-foreground focus:not-sr-only focus:fixed focus:top-2 focus:left-2"
      >
        Ir para o conteúdo
      </a>
      <aside className="sticky top-0 hidden h-dvh flex-col gap-6 overflow-y-auto border-r bg-background px-2 py-5 lg:flex print:hidden">
        <p className="text-center text-xs font-semibold text-primary">Agendamento Estética</p>
        <SideMenu />
      </aside>
      <div className="flex min-w-0 flex-col">
        <header className="sticky top-0 z-30 flex h-14 items-center gap-2 border-b bg-background px-4 sm:px-6 print:hidden">
          <HeaderImage />
          <UnitSwitcher />
          <div className="ml-auto">
            <UserMenu />
          </div>
        </header>
        <BackgroundImage />
        <main id="conteudo" tabIndex={-1} className="relative mx-auto w-full max-w-6xl flex-1 px-4 py-6 outline-none max-lg:pb-24 sm:px-6 sm:py-8 print:pb-0">
          {children}
        </main>
        <BottomBar />
      </div>
    </div>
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
