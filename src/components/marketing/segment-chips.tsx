const SEGMENTS = [
  "Schools",
  "Colleges",
  "Universities",
  "Engineering Colleges",
  "Medical Colleges",
  "Nursing Colleges",
  "Polytechnics",
  "Coaching Institutes",
  "International Schools",
  "EdTech Companies",
  "Research Institutes",
  "NGOs",
  "Training Centers",
];

export function SegmentChips() {
  return (
    <section id="institutions" className="border-y border-border bg-muted/40 py-10">
      <div className="mx-auto max-w-[1200px] px-6">
        <p className="mb-4 text-center text-xs font-semibold uppercase tracking-wide text-muted-foreground">
          Built for every kind of educational institution
        </p>
        <ul className="flex flex-wrap justify-center gap-2">
          {SEGMENTS.map((segment) => (
            <li
              key={segment}
              className="rounded-full border border-border bg-card px-3.5 py-1.5 text-sm text-foreground"
            >
              {segment}
            </li>
          ))}
        </ul>
      </div>
    </section>
  );
}
