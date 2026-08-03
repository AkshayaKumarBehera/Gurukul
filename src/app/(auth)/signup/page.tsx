import type { Metadata } from "next";
import { SignupForm } from "@/features/auth/signup-form";

export const metadata: Metadata = { title: "Create your account" };

export default function SignupPage() {
  return (
    <>
      <h1 className="mb-6 font-serif text-2xl font-bold">Create your account</h1>
      <SignupForm />
    </>
  );
}
