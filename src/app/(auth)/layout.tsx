import { Logo } from "@/components/shared/logo";

export default function AuthLayout({ children }: { children: React.ReactNode }) {
  return (
    <div className="grid min-h-screen flex-1 md:grid-cols-2">
      <main id="main-content" className="flex flex-col justify-center px-6 py-12 sm:px-12 md:px-16">
        <div className="mb-8">
          <Logo />
        </div>
        <div className="w-full max-w-sm">{children}</div>
      </main>
      <div
        aria-hidden="true"
        className="relative hidden overflow-hidden bg-brand-soft md:flex md:flex-col md:items-center md:justify-center"
      >
        <div className="max-w-sm px-10 text-center">
          <p className="font-serif text-2xl font-semibold text-brand">
            &ldquo;Hiring for education, done right.&rdquo;
          </p>
          <p className="mt-3 text-sm text-brand/80">
            2,500+ institutions and 350,000+ verified educators, on one platform.
          </p>
        </div>
      </div>
    </div>
  );
}
