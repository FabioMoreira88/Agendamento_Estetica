export default function PublicLayout({ children }: { children: React.ReactNode }) {
  return (
    <main className="flex min-h-dvh flex-col items-center justify-center px-4 py-10">
      <div className="w-full max-w-sm">
        <p className="mb-6 text-center text-lg font-semibold text-primary">Agendamento Estética</p>
        <div className="rounded-lg border bg-card p-6">{children}</div>
      </div>
    </main>
  );
}
