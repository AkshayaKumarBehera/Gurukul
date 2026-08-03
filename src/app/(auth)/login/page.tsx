import type { Metadata } from "next";
import { LoginForm } from "@/features/auth/login-form";

export const metadata: Metadata = { title: "Log in" };

export default function LoginPage() {
  return (
    <>
      <h1 className="mb-6 font-serif text-2xl font-bold">Log in</h1>
      <LoginForm />
    </>
  );
}
