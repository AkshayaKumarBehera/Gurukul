"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { useForm } from "react-hook-form";
import { useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { CheckCircle } from "@phosphor-icons/react";

import { Button } from "@/components/ui/button";
import { Textarea } from "@/components/ui/textarea";
import { Label } from "@/components/ui/label";
import {
  Sheet,
  SheetContent,
  SheetHeader,
  SheetTitle,
  SheetDescription,
  SheetFooter,
  SheetTrigger,
  SheetClose,
} from "@/components/ui/sheet";
import { apiClient, ApiError, getErrorMessage } from "@/lib/api-client";
import { useAppSelector } from "@/store/hooks";
import type { Job } from "@/types";

interface ApplyFormValues {
  coverNote: string;
}

export function ApplySheet({ job }: { job: Job }) {
  const router = useRouter();
  const queryClient = useQueryClient();
  const user = useAppSelector((s) => s.auth.user);
  const [open, setOpen] = useState(false);
  const {
    register,
    handleSubmit,
    reset,
    formState: { isSubmitting },
  } = useForm<ApplyFormValues>({ defaultValues: { coverNote: "" } });

  async function onSubmit(values: ApplyFormValues) {
    if (!user) {
      toast.error("Log in as a candidate to apply");
      setOpen(false);
      router.push("/login");
      return;
    }
    try {
      await apiClient.post(`/jobs/${job.id}/apply`, { coverNote: values.coverNote || undefined });
      toast.success(`Application submitted to ${job.institution.displayName}`);
      queryClient.invalidateQueries({ queryKey: ["applications"] });
      reset();
      setOpen(false);
    } catch (error) {
      if (error instanceof ApiError && error.status === 409) {
        toast.error("You've already applied to this role");
      } else {
        toast.error(getErrorMessage(error, "Couldn't submit your application. Please try again."));
      }
    }
  }

  return (
    <Sheet open={open} onOpenChange={setOpen}>
      <SheetTrigger render={<Button size="lg" className="w-full" />}>Apply Now</SheetTrigger>
      <SheetContent side="bottom" className="mx-auto max-w-lg rounded-t-lg">
        <SheetHeader>
          <SheetTitle>Applying to: {job.title}</SheetTitle>
          <SheetDescription>{job.institution.displayName}</SheetDescription>
        </SheetHeader>
        <form onSubmit={handleSubmit(onSubmit)} className="flex flex-col gap-4 px-4">
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="coverNote">Cover note (optional)</Label>
            <Textarea
              id="coverNote"
              rows={4}
              placeholder="Tell the institution why you're a great fit…"
              {...register("coverNote")}
            />
          </div>
          <ul className="flex flex-col gap-1.5 text-sm text-muted-foreground">
            <li className="flex items-center gap-2">
              <CheckCircle size={16} weight="fill" className="text-success" /> Resume attached
            </li>
            <li className="flex items-center gap-2">
              <CheckCircle size={16} weight="fill" className="text-success" /> Degree certificate verified
            </li>
          </ul>
          <SheetFooter className="flex-row gap-2 px-0">
            <SheetClose render={<Button type="button" variant="outline" className="flex-1" />}>
              Cancel
            </SheetClose>
            <Button type="submit" className="flex-1" disabled={isSubmitting}>
              {isSubmitting ? "Submitting…" : "Submit Application"}
            </Button>
          </SheetFooter>
        </form>
      </SheetContent>
    </Sheet>
  );
}
