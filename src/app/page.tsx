import { SiteHeader } from "@/components/shared/site-header";
import { SiteFooter } from "@/components/shared/site-footer";
import { HeroSection } from "@/components/marketing/hero-section";
import { FeatureGrid } from "@/components/marketing/feature-grid";
import { SegmentChips } from "@/components/marketing/segment-chips";
import { StatBand } from "@/components/marketing/stat-band";

export default function HomePage() {
  return (
    <div className="flex min-h-full flex-1 flex-col">
      <SiteHeader />
      <main id="main-content" className="flex-1">
        <HeroSection />
        <SegmentChips />
        <FeatureGrid />
        <StatBand />
      </main>
      <SiteFooter />
    </div>
  );
}
