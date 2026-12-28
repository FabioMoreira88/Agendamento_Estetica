import Link from "next/link";
import { Button } from "@/components/ui/button";

export default function NotFound() {
  return (
    <main className="mx-auto flex min-h-dvh max-w-md flex-col items-start justify-center gap-4 p-6">
      <h1 className="text-xl font-semibold">Página não encontrada</h1>
      <p className="text-muted-foreground">O endereço pode ter mudado ou estar incompleto.</p>
      <Button asChild>
        <Link href="/">Ir para o início</Link>
      </Button>
    </main>
  );
}
