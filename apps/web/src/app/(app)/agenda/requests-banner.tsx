"use client";

import { useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { useSession } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import { todayIn } from "@/lib/appointments";
import { requestsQuery } from "@/lib/requests";

/** Sem este aviso, um pedido para daqui a semanas passaria despercebido na agenda do dia. */
export function RequestsBanner({ unitId }: { unitId: string | undefined }) {
  const { unit } = useSession();
  const requests = useQuery(requestsQuery({ unitId, from: todayIn(unit?.timeZone) }, 0, 1));
  const total = requests.data?.totalItems ?? 0;
  if (total === 0) return null;
  return (
    <div className="mb-4 flex flex-wrap items-center justify-between gap-3 rounded-lg border border-primary/40 bg-primary/5 p-4">
      <p>
        {total === 1
          ? "1 pedido do aplicativo espera a sua resposta."
          : `${total} pedidos do aplicativo esperam a sua resposta.`}
      </p>
      <Button size="sm" asChild>
        <Link href="/agenda/pedidos">Ver pedidos</Link>
      </Button>
    </div>
  );
}
