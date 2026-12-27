import { connection } from "next/server";
import { isApiHealthy } from "@/lib/api-health";

export default async function HomePage() {
  await connection();
  const healthy = await isApiHealthy();

  return (
    <main className="mx-auto flex min-h-dvh max-w-xl flex-col justify-center gap-4 p-6">
      <h1 className="text-3xl font-semibold">Agendamento Estética</h1>
      <p role="status" className={healthy ? "text-emerald-700" : "text-red-700"}>
        {healthy
          ? "O sistema está funcionando."
          : "O sistema está indisponível. Tente novamente em alguns minutos."}
      </p>
    </main>
  );
}
