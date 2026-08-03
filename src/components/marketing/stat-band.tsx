const STATS = [
  { value: "1,200+", label: "hires per month" },
  { value: "< 72h", label: "to first qualified applicant" },
  { value: "95%", label: "of teaching hires verified pre-offer" },
];

export function StatBand() {
  return (
    <section className="mx-auto max-w-[1200px] px-6 py-16">
      <div className="grid gap-6 rounded-lg border border-border bg-brand-soft p-8 sm:grid-cols-3">
        {STATS.map((stat) => (
          <div key={stat.label} className="text-center">
            <p className="font-mono text-3xl font-bold tabular-nums text-brand">{stat.value}</p>
            <p className="mt-1 text-sm text-muted-foreground">{stat.label}</p>
          </div>
        ))}
      </div>
    </section>
  );
}
