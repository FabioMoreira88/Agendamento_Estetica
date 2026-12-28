import { getProfile, type Profile, type TokenResponse } from "@agendamento-estetica/api-client";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { createContext, use, useEffect, useState, type ReactNode } from "react";
import { endSession, refreshSession, startSession, watchSession } from "@/lib/session";

type Status = "loading" | "offline" | "out" | "in";

type Session = {
  status: Status;
  profile: Profile | undefined;
  /** Se a pessoa usa a área do cliente. */
  isClient: boolean;
  enter: (tokens: TokenResponse) => Promise<void>;
  leave: () => Promise<void>;
  retry: () => void;
};

const SessionContext = createContext<Session | undefined>(undefined);

export const PROFILE_KEY = ["profile"];

export function useSession(): Session {
  const session = use(SessionContext);
  if (!session) throw new Error("useSession fora do SessionProvider");
  return session;
}

export function SessionProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient();
  const [active, setActive] = useState<boolean>();
  const [offline, setOffline] = useState(false);
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    let current = true;
    refreshSession().then((result) => {
      if (!current) return;
      setOffline(result === "unavailable");
      if (result !== "unavailable") setActive(result === "active");
    });
    return () => {
      current = false;
    };
  }, [attempt]);

  // Outra pessoa pode entrar no mesmo aparelho, então nada da sessão anterior fica na memória.
  useEffect(
    () =>
      watchSession(() => {
        queryClient.clear();
        setActive(false);
      }),
    [queryClient],
  );

  const profile = useQuery({
    queryKey: PROFILE_KEY,
    queryFn: async () => (await getProfile({ throwOnError: true })).data,
    enabled: active === true,
  });

  const status: Status =
    active === false
      ? "out"
      : offline || (profile.isError && !profile.data)
        ? "offline"
        : active && profile.data
          ? "in"
          : "loading";

  return (
    <SessionContext
      value={{
        status,
        profile: active ? profile.data : undefined,
        isClient: profile.data?.access.some(({ role }) => role === "CLIENT") ?? false,
        enter: async (tokens) => {
          queryClient.clear();
          await startSession(tokens);
          setActive(true);
        },
        leave: async () => {
          await endSession();
          queryClient.clear();
          setActive(false);
        },
        retry: () => {
          setOffline(false);
          if (active) profile.refetch();
          else setAttempt((previous) => previous + 1);
        },
      }}
    >
      {children}
    </SessionContext>
  );
}
