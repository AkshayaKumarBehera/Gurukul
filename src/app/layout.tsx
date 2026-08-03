import type { Metadata, Viewport } from "next";
import { Providers } from "@/lib/providers";
import { SkipLink } from "@/components/shared/skip-link";
import "./globals.css";

export const metadata: Metadata = {
  title: {
    default: "Gurukul — Hiring for Education, Done Right",
    template: "%s · Gurukul",
  },
  description:
    "The AI-powered recruitment platform built exclusively for schools, colleges, universities, and every institution that hires educators and campus staff.",
};

export const viewport: Viewport = {
  width: "device-width",
  initialScale: 1,
  themeColor: [
    { media: "(prefers-color-scheme: light)", color: "#F5F6F8" },
    { media: "(prefers-color-scheme: dark)", color: "#0F1216" },
  ],
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="en" className="h-full antialiased" suppressHydrationWarning>
      <body className="min-h-full flex flex-col font-sans">
        <Providers>
          <SkipLink />
          {children}
        </Providers>
      </body>
    </html>
  );
}
