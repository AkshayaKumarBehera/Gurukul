"use client";

import { useEffect, useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { toast } from "sonner";
import { PencilSimple, GraduationCap } from "@phosphor-icons/react";

import { Avatar, AvatarFallback } from "@/components/ui/avatar";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Progress } from "@/components/ui/progress";
import { Skeleton } from "@/components/ui/skeleton";
import { Tabs, TabsList, TabsTrigger, TabsContent } from "@/components/ui/tabs";
import { VerificationStatusPill } from "@/components/shared/status-pill";
import { getErrorMessage } from "@/lib/api-client";
import { useProfileQuery, useUpdateHeadlineMutation } from "./api";

const headlineSchema = z.object({
  headline: z.string().min(4, "Headline is too short"),
});
type HeadlineValues = z.infer<typeof headlineSchema>;

export function ProfileView() {
  const { data: profile, isLoading } = useProfileQuery();
  const updateHeadline = useUpdateHeadlineMutation();
  const [editing, setEditing] = useState(false);

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<HeadlineValues>({
    resolver: zodResolver(headlineSchema),
    defaultValues: { headline: "" },
  });

  useEffect(() => {
    if (profile) reset({ headline: profile.headline });
  }, [profile, reset]);

  async function onSubmit(values: HeadlineValues) {
    try {
      await updateHeadline.mutateAsync({ headline: values.headline });
      setEditing(false);
      toast.success("Profile updated");
    } catch (error) {
      toast.error(getErrorMessage(error, "Couldn't update your profile."));
    }
  }

  if (isLoading || !profile) {
    return (
      <div className="mx-auto grid max-w-4xl gap-6 p-4 md:grid-cols-3 md:p-8">
        <div className="md:col-span-2 flex flex-col gap-4">
          <Skeleton className="h-16 w-full rounded-md" />
          <Skeleton className="h-48 w-full rounded-md" />
        </div>
        <Skeleton className="h-32 rounded-md" />
      </div>
    );
  }

  const initials = profile.fullName
    .split(" ")
    .map((p) => p[0])
    .join("");

  return (
    <div className="mx-auto grid max-w-4xl gap-6 p-4 md:grid-cols-3 md:p-8">
      <div className="md:col-span-2">
        <div className="flex items-start gap-4">
          <Avatar className="size-16">
            <AvatarFallback className="bg-brand-soft text-lg font-semibold text-brand">
              {initials}
            </AvatarFallback>
          </Avatar>
          <div className="flex-1">
            <h2 className="font-serif text-xl font-bold">{profile.fullName}</h2>
            {editing ? (
              <form onSubmit={handleSubmit(onSubmit)} className="mt-2 flex flex-col gap-2">
                <Label htmlFor="headline" className="sr-only">
                  Headline
                </Label>
                <Input id="headline" {...register("headline")} aria-invalid={!!errors.headline} />
                {errors.headline && (
                  <p role="alert" className="text-sm text-critical">
                    {errors.headline.message}
                  </p>
                )}
                <div className="flex gap-2">
                  <Button type="submit" size="sm" disabled={isSubmitting}>
                    {isSubmitting ? "Saving…" : "Save"}
                  </Button>
                  <Button type="button" size="sm" variant="outline" onClick={() => setEditing(false)}>
                    Cancel
                  </Button>
                </div>
              </form>
            ) : (
              <p className="mt-1 text-sm text-muted-foreground">
                {profile.headline || "Add a headline to help institutions find you"}
              </p>
            )}
          </div>
          {!editing && (
            <Button variant="ghost" size="icon" aria-label="Edit profile" onClick={() => setEditing(true)}>
              <PencilSimple size={18} />
            </Button>
          )}
        </div>

        <Tabs defaultValue="education" className="mt-6">
          <TabsList>
            <TabsTrigger value="education">Education</TabsTrigger>
            <TabsTrigger value="credentials">Credentials</TabsTrigger>
            <TabsTrigger value="documents">Documents</TabsTrigger>
          </TabsList>
          <TabsContent value="education" className="mt-4 flex flex-col gap-3">
            {profile.education.length === 0 && (
              <p className="text-sm text-muted-foreground">No education added yet.</p>
            )}
            {profile.education.map((edu, i) => (
              <div key={i} className="flex items-start gap-3 border-b border-border pb-3">
                <GraduationCap size={20} className="mt-0.5 text-brand" />
                <div>
                  <p className="font-medium">
                    {edu.degree}, {edu.fieldOfStudy}
                  </p>
                  <p className="text-sm text-muted-foreground">
                    {edu.institutionName} · {edu.endYear}
                  </p>
                </div>
              </div>
            ))}
          </TabsContent>
          <TabsContent value="credentials" className="mt-4 flex flex-col gap-3">
            {profile.credentials.length === 0 && (
              <p className="text-sm text-muted-foreground">No credentials added yet.</p>
            )}
            {profile.credentials.map((cred, i) => (
              <div key={i} className="flex items-center justify-between border-b border-border pb-3">
                <div>
                  <p className="font-medium">{cred.type}</p>
                  <p className="text-sm text-muted-foreground">{cred.issuingBody}</p>
                </div>
                <VerificationStatusPill status={cred.status} />
              </div>
            ))}
          </TabsContent>
          <TabsContent value="documents" className="mt-4 text-sm text-muted-foreground">
            Resume.pdf, Degree-Certificate.pdf — uploaded and verified.
          </TabsContent>
        </Tabs>
      </div>

      <Card className="h-fit gap-3 p-5">
        <p className="text-xs font-semibold uppercase tracking-wide text-muted-foreground">
          Profile completeness
        </p>
        <Progress value={profile.profileCompleteness} className="h-2" />
        <p className="font-mono text-sm text-muted-foreground">
          {profile.profileCompleteness}% complete
        </p>
      </Card>
    </div>
  );
}
