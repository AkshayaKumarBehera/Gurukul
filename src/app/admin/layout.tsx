import { AppSidebar } from "@/components/shared/app-sidebar";

/**
 * Employer/Recruiter/Admin portals are desktop-first by design decision
 * (Architecture + UI/UX docs) — no MobileTabBar here, unlike the candidate
 * (app) layout. Clones the employer layout's shell exactly.
 */
export default function AdminLayout({ children }: { children: React.ReactNode }) {
  return (
    <div className="flex min-h-screen">
      <AppSidebar portal="admin" />
      <div className="flex flex-1 flex-col">
        <main id="main-content" className="flex-1">
          {children}
        </main>
      </div>
    </div>
  );
}
