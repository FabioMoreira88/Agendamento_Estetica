"use client";

import { findColor, getProfile, type Profile, type UnitSummary } from "@agendamento-estetica/api-client";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { usePathname, useRouter } from "next/navigation";
import { createContext, use, useCallback, useEffect, useLayoutEffect, useMemo, useState } from "react";
import { Button } from "@/components/ui/button";
import { hasEveryUnit } from "@/lib/access";
import { toProblem } from "@/lib/problem";
import { refreshSession, watchSession, type RefreshResult } from "@/lib/session";
import { applyUnitColor, clearUnitColor } from "@/lib/unit-color";

type Session = {
  profile: Profile;
  /** Ausente quando a pessoa está vendo todas as unidades. */
  unit: UnitSummary | undefined;
  selectUnit: (id: string | undefined) => void;
};

const SessionContext = createContext<Session | null>(null);

export const PROFILE_KEY = ["profile"];

export function useSession(): Session {
  const session = use(SessionContext);
  if (!session) throw new Error("useSession precisa estar dentro de SessionProvider");
  return session;
}

export function SessionProvider({ children }: { children: React.ReactNode }) {
  const router = useRouter();
  const pathname = usePathname();
  const queryClient = useQueryClient();
  const [status, setStatus] = useState<RefreshResult | "loading">("loading");

  const check = useCallback(async () => {
    setStatus("loading");
    setStatus(await refreshSession());
  }, []);

  useEffect(() => {
    let current = true;
    void refreshSession().then((result) => {
      if (current) setStatus(result);
    });
    const stopWatching = watchSession(() => setStatus("ended"));
    return () => {
      current = false;
      stopWatching();
    };
  }, []);

  useEffect(() => {
    if (status !== "ended") return;
    queryClient.clear();
    router.replace(pathname === "/" ? "/entrar" : `/entrar?voltar=${encodeURIComponent(pathname)}`);
  }, [status, pathname, queryClient, router]);

  const profile = useQuery({
    queryKey: PROFILE_KEY,
    queryFn: async () => (await getProfile({ throwOnError: true })).data,
    enabled: status === "active",
  });

  if (status === "unavailable" || (status === "active" && profile.isError)) {
    return (
      <main className="mx-auto flex min-h-dvh max-w-md flex-col items-start justify-center gap-4 p-6">
        <h1 className="text-xl font-semibold">O sistema está indisponível</h1>
        <p className="text-muted-foreground">{toProblem(profile.error).detail}</p>
        <Button onClick={() => (profile.isError ? profile.refetch() : check())}>Tentar novamente</Button>
      </main>
    );
  }
  if (status !== "active" || !profile.data) {
    return (
      <p role="status" className="flex min-h-dvh items-center justify-center text-muted-foreground">
        Carregando…
      </p>
    );
  }
  return <UnitSelection profile={profile.data}>{children}</UnitSelection>;
}

function UnitSelection({ profile, children }: { profile: Profile; children: React.ReactNode }) {
  const storageKey = `unidade:${profile.id}`;
  const [unitId, setUnitId] = useState<string | undefined>(() => localStorage.getItem(storageKey) ?? undefined);

  const session = useMemo<Session>(() => {
    const onlyUnit = !hasEveryUnit(profile) && profile.units.length === 1 ? profile.units[0] : undefined;
    return {
      profile,
      unit: onlyUnit ?? profile.units.find((unit) => unit.id === unitId),
      selectUnit: (id) => {
        setUnitId(id);
        if (id) localStorage.setItem(storageKey, id);
        else localStorage.removeItem(storageKey);
      },
    };
  }, [profile, unitId, storageKey]);

  const color = findColor(session.unit, profile.units);
  useLayoutEffect(() => {
    applyUnitColor(color);
    return clearUnitColor;
  }, [color]);

  return <SessionContext value={session}>{children}</SessionContext>;
}
