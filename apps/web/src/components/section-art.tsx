import { illustration, type Illustration } from "@agendamento-estetica/illustrations";
import { cn } from "@/lib/utils";

/** Só enfeite: o nome da divisão fica sempre escrito ao lado. As cores seguem o tema claro ou escuro. */
export function SectionArt({ name, className }: { name: Illustration; className?: string }) {
  return (
    <span
      aria-hidden
      className={cn("block aspect-5/3 shrink-0 [&>svg]:size-full", className)}
      // O desenho é um texto fixo do nosso código.
      dangerouslySetInnerHTML={{ __html: illustration(name, "currentColor", "var(--card)") }}
    />
  );
}
