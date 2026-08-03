import { AppSidebar } from "@/components/shared/app-sidebar";
import { MobileTabBar } from "@/components/shared/mobile-tabbar";

export default function AppLayout({ children }: { children: React.ReactNode }) {
  return (
    <div className="flex min-h-screen">
      <AppSidebar portal="candidate" />
      <div className="flex flex-1 flex-col pb-16 md:pb-0">
        <main id="main-content" className="flex-1">
          {children}
        </main>
      </div>
      <MobileTabBar />
    </div>
  );
}
