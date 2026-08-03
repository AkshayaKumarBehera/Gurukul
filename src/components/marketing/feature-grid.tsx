import { Brain, ShieldCheck, Kanban, DeviceMobile } from "@phosphor-icons/react/dist/ssr";
import { Card } from "@/components/ui/card";

const FEATURES = [
  {
    icon: Brain,
    title: "AI Resume Matching",
    body: "Structured qualification and subject matching — ranked with a rationale, not a black box.",
  },
  {
    icon: ShieldCheck,
    title: "Verification",
    body: "Degrees, licenses, and experience letters verified before an offer, not after.",
  },
  {
    icon: Kanban,
    title: "Applicant Tracking",
    body: "A pipeline built for academic hiring cycles, approvals, and compliance.",
  },
  {
    icon: DeviceMobile,
    title: "Multi-portal",
    body: "Web, Android, and iOS — one candidate experience across every device.",
  },
];

export function FeatureGrid() {
  return (
    <section className="mx-auto max-w-[1200px] px-6 py-16">
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        {FEATURES.map((feature) => (
          <Card key={feature.title} className="gap-3 p-6">
            <feature.icon size={24} className="text-brand" aria-hidden />
            <h3 className="font-serif text-lg font-semibold">{feature.title}</h3>
            <p className="text-sm text-muted-foreground">{feature.body}</p>
          </Card>
        ))}
      </div>
    </section>
  );
}
