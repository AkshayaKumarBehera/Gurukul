"use client";

import { useRouter } from "next/navigation";
import Link from "next/link";
import { Controller, useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { GraduationCap, Buildings } from "@phosphor-icons/react";
import { toast } from "sonner";

import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Checkbox } from "@/components/ui/checkbox";
import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { useAppDispatch } from "@/store/hooks";
import { signInStart, signInSuccess, signInFailure } from "@/store/slices/auth-slice";
import { getErrorMessage } from "@/lib/api-client";
import { signup } from "./api";
import { resolvePortalHome } from "./resolve-portal-home";
import { signupSchema, INSTITUTION_TYPES, type SignupValues } from "./schemas";

export function SignupForm() {
  const router = useRouter();
  const dispatch = useAppDispatch();

  const {
    register,
    control,
    handleSubmit,
    watch,
    formState: { errors, isSubmitting },
  } = useForm<SignupValues>({
    resolver: zodResolver(signupSchema),
    defaultValues: {
      role: "candidate",
      fullName: "",
      email: "",
      password: "",
      institutionName: "",
      institutionType: "",
      agreeToTerms: undefined as unknown as true,
    },
  });

  const role = watch("role");

  async function onSubmit(values: SignupValues) {
    dispatch(signInStart());
    try {
      const user = await signup({
        fullName: values.fullName,
        email: values.email,
        password: values.password,
        role: values.role === "candidate" ? "CANDIDATE" : "INSTITUTION_ADMIN",
        institutionName: values.role === "institution_admin" ? values.institutionName : undefined,
        institutionType: values.role === "institution_admin" ? values.institutionType : undefined,
      });
      dispatch(signInSuccess(user));
      toast.success("Account created — welcome to Gurukul!");
      router.push(resolvePortalHome(user.roles));
    } catch (error) {
      const message = getErrorMessage(error, "Couldn't create your account. Please try again.");
      dispatch(signInFailure(message));
      toast.error(message);
    }
  }

  return (
    <form onSubmit={handleSubmit(onSubmit)} noValidate className="flex flex-col gap-4">
      <Controller
        control={control}
        name="role"
        render={({ field }) => (
          <Tabs value={field.value} onValueChange={field.onChange}>
            <TabsList className="w-full">
              <TabsTrigger value="candidate" className="flex-1 gap-1.5">
                <GraduationCap size={16} /> Candidate
              </TabsTrigger>
              <TabsTrigger value="institution_admin" className="flex-1 gap-1.5">
                <Buildings size={16} /> Institution
              </TabsTrigger>
            </TabsList>
          </Tabs>
        )}
      />

      <div className="flex flex-col gap-1.5">
        <Label htmlFor="fullName">Full name</Label>
        <Input id="fullName" autoComplete="name" aria-invalid={!!errors.fullName} {...register("fullName")} />
        {errors.fullName && (
          <p role="alert" className="text-sm text-critical">
            {errors.fullName.message}
          </p>
        )}
      </div>

      <div className="flex flex-col gap-1.5">
        <Label htmlFor="signup-email">Email</Label>
        <Input
          id="signup-email"
          type="email"
          autoComplete="email"
          aria-invalid={!!errors.email}
          {...register("email")}
        />
        {errors.email && (
          <p role="alert" className="text-sm text-critical">
            {errors.email.message}
          </p>
        )}
      </div>

      <div className="flex flex-col gap-1.5">
        <Label htmlFor="signup-password">Password</Label>
        <Input
          id="signup-password"
          type="password"
          autoComplete="new-password"
          aria-invalid={!!errors.password}
          {...register("password")}
        />
        {errors.password && (
          <p role="alert" className="text-sm text-critical">
            {errors.password.message}
          </p>
        )}
      </div>

      {role === "institution_admin" && (
        <>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="institutionName">Institution name</Label>
            <Input
              id="institutionName"
              autoComplete="organization"
              aria-invalid={!!errors.institutionName}
              {...register("institutionName")}
            />
            {errors.institutionName && (
              <p role="alert" className="text-sm text-critical">
                {errors.institutionName.message}
              </p>
            )}
          </div>

          <div className="flex flex-col gap-1.5">
            <Label htmlFor="institutionType">Institution type</Label>
            <Controller
              control={control}
              name="institutionType"
              render={({ field }) => (
                <Select value={field.value} onValueChange={field.onChange}>
                  <SelectTrigger id="institutionType" aria-invalid={!!errors.institutionType}>
                    <SelectValue placeholder="Select a type" />
                  </SelectTrigger>
                  <SelectContent>
                    {INSTITUTION_TYPES.map((t) => (
                      <SelectItem key={t.value} value={t.value}>
                        {t.label}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              )}
            />
            {errors.institutionType && (
              <p role="alert" className="text-sm text-critical">
                {errors.institutionType.message}
              </p>
            )}
          </div>
        </>
      )}

      <Controller
        control={control}
        name="agreeToTerms"
        render={({ field }) => (
          <div className="flex items-start gap-2">
            <Checkbox
              id="agreeToTerms"
              checked={field.value === true}
              onCheckedChange={(checked) => field.onChange(checked === true)}
              aria-invalid={!!errors.agreeToTerms}
            />
            <Label htmlFor="agreeToTerms" className="text-sm font-normal text-muted-foreground">
              I agree to the Terms of Service and Privacy Policy
            </Label>
          </div>
        )}
      />
      {errors.agreeToTerms && (
        <p role="alert" className="-mt-2 text-sm text-critical">
          {errors.agreeToTerms.message}
        </p>
      )}

      <Button type="submit" size="lg" disabled={isSubmitting} className="mt-2">
        {isSubmitting ? "Creating account…" : "Create account"}
      </Button>

      <p className="text-center text-sm text-muted-foreground">
        Already have an account?{" "}
        <Link href="/login" className="font-medium text-brand hover:underline">
          Log in
        </Link>
      </p>
    </form>
  );
}
