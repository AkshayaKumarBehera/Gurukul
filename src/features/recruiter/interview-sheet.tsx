"use client";

import { useEffect, useState } from "react";
import { Controller, useForm } from "react-hook-form";
import { toast } from "sonner";

import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import {
  Sheet,
  SheetContent,
  SheetHeader,
  SheetTitle,
  SheetDescription,
  SheetFooter,
  SheetTrigger,
} from "@/components/ui/sheet";
import { Skeleton } from "@/components/ui/skeleton";
import { getErrorMessage } from "@/lib/api-client";
import { InterviewStatusBadge } from "./status-badges";
import {
  INTERVIEW_STATUS_TRANSITIONS,
  useApplicationInterviewsQuery,
  useRescheduleInterviewMutation,
  useScheduleInterviewMutation,
  useUpdateInterviewStatusMutation,
} from "./api";
import type { ApiInterview } from "@/lib/api-types";

interface InterviewFormValues {
  scheduledAt: string;
  durationMinutes: string;
  mode: string;
  location: string;
  meetingLink: string;
  interviewerUserIds: string;
}

const EMPTY_FORM: InterviewFormValues = {
  scheduledAt: "",
  durationMinutes: "60",
  mode: "VIDEO",
  location: "",
  meetingLink: "",
  interviewerUserIds: "",
};

/** "2026-08-01T14:30" (datetime-local) -> instant string, or "" if invalid/blank. */
function toIsoInstant(localValue: string): string | null {
  if (!localValue) return null;
  const date = new Date(localValue);
  if (Number.isNaN(date.getTime())) return null;
  return date.toISOString();
}

/** Instant string -> "2026-08-01T14:30" for pre-filling the datetime-local input on reschedule. */
function toLocalInput(instant: string): string {
  const date = new Date(instant);
  const pad = (n: number) => String(n).padStart(2, "0");
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

function formatScheduledAt(instant: string): string {
  return new Date(instant).toLocaleString(undefined, {
    dateStyle: "medium",
    timeStyle: "short",
  });
}

export function InterviewSheet({
  applicationId,
  candidateName,
  triggerLabel = "Interviews",
  triggerVariant = "outline",
  triggerSize = "sm",
}: {
  applicationId: string;
  candidateName: string;
  triggerLabel?: string;
  triggerVariant?: React.ComponentProps<typeof Button>["variant"];
  triggerSize?: React.ComponentProps<typeof Button>["size"];
}) {
  const [open, setOpen] = useState(false);
  const [editingInterview, setEditingInterview] = useState<ApiInterview | null>(null);
  const [completingId, setCompletingId] = useState<string | null>(null);
  const [feedback, setFeedback] = useState("");

  const { data: interviews, isLoading } = useApplicationInterviewsQuery(open ? applicationId : null);
  const scheduleMutation = useScheduleInterviewMutation();
  const rescheduleMutation = useRescheduleInterviewMutation();
  const statusMutation = useUpdateInterviewStatusMutation();

  const { register, handleSubmit, watch, reset, control, formState: { isSubmitting } } =
    useForm<InterviewFormValues>({ defaultValues: EMPTY_FORM });
  const mode = watch("mode");

  useEffect(() => {
    if (editingInterview) {
      reset({
        scheduledAt: toLocalInput(editingInterview.scheduledAt),
        durationMinutes: String(editingInterview.durationMinutes),
        mode: editingInterview.mode,
        location: editingInterview.location ?? "",
        meetingLink: editingInterview.meetingLink ?? "",
        interviewerUserIds: editingInterview.interviewerUserIds.join(", "),
      });
    } else {
      reset(EMPTY_FORM);
    }
  }, [editingInterview, reset]);

  async function onSubmit(values: InterviewFormValues) {
    const scheduledAt = toIsoInstant(values.scheduledAt);
    if (!scheduledAt) {
      toast.error("Pick a valid date/time in the future");
      return;
    }
    if (values.mode === "ONSITE" && !values.location.trim()) {
      toast.error("Location is required for an onsite interview");
      return;
    }
    if (values.mode === "VIDEO" && !values.meetingLink.trim()) {
      toast.error("A meeting link is required for a video interview");
      return;
    }
    const interviewerUserIds = values.interviewerUserIds
      .split(",")
      .map((id) => id.trim())
      .filter(Boolean);

    const payload = {
      scheduledAt,
      durationMinutes: Number(values.durationMinutes) || 0,
      mode: values.mode,
      location: values.mode === "ONSITE" ? values.location.trim() : null,
      meetingLink: values.mode === "VIDEO" ? values.meetingLink.trim() : null,
      interviewerUserIds,
    };

    try {
      if (editingInterview) {
        await rescheduleMutation.mutateAsync({
          id: editingInterview.id,
          applicationId,
          ...payload,
        });
        toast.success("Interview rescheduled");
      } else {
        await scheduleMutation.mutateAsync({ applicationId, ...payload });
        toast.success("Interview scheduled");
      }
      setEditingInterview(null);
    } catch (error) {
      toast.error(getErrorMessage(error, "Couldn't save the interview. Please try again."));
    }
  }

  async function handleStatusChange(interview: ApiInterview, status: string) {
    try {
      await statusMutation.mutateAsync({
        id: interview.id,
        applicationId,
        status,
        feedback: status === "COMPLETED" ? feedback || undefined : undefined,
      });
      toast.success(status === "COMPLETED" ? "Interview marked completed" : "Interview cancelled");
      setCompletingId(null);
      setFeedback("");
    } catch (error) {
      toast.error(getErrorMessage(error, "Couldn't update the interview status."));
    }
  }

  return (
    <Sheet
      open={open}
      onOpenChange={(next) => {
        setOpen(next);
        if (!next) {
          setEditingInterview(null);
          setCompletingId(null);
        }
      }}
    >
      <SheetTrigger render={<Button variant={triggerVariant} size={triggerSize} />}>
        {triggerLabel}
      </SheetTrigger>
      <SheetContent className="overflow-y-auto">
        <SheetHeader>
          <SheetTitle>Interviews</SheetTitle>
          <SheetDescription>{candidateName}</SheetDescription>
        </SheetHeader>

        <div className="flex flex-col gap-3 px-4">
          {isLoading ? (
            <div className="flex flex-col gap-2">
              <Skeleton className="h-16 rounded-md" />
              <Skeleton className="h-16 rounded-md" />
            </div>
          ) : interviews && interviews.length > 0 ? (
            interviews.map((interview) => {
              const nextStatuses = INTERVIEW_STATUS_TRANSITIONS[interview.status] ?? [];
              const canReschedule =
                interview.status === "SCHEDULED" || interview.status === "RESCHEDULED";
              return (
                <div key={interview.id} className="rounded-lg border border-border p-3">
                  <div className="flex items-start justify-between gap-2">
                    <div>
                      <p className="text-sm font-medium">{formatScheduledAt(interview.scheduledAt)}</p>
                      <p className="text-xs text-muted-foreground">
                        {interview.durationMinutes} min · {interview.mode}
                        {interview.mode === "ONSITE" && interview.location
                          ? ` · ${interview.location}`
                          : null}
                      </p>
                    </div>
                    <InterviewStatusBadge status={interview.status} />
                  </div>
                  {interview.mode === "VIDEO" && interview.meetingLink && (
                    <a
                      href={interview.meetingLink}
                      target="_blank"
                      rel="noreferrer"
                      className="mt-1 block truncate text-xs text-primary underline underline-offset-2"
                    >
                      {interview.meetingLink}
                    </a>
                  )}
                  {interview.feedback && (
                    <p className="mt-2 rounded-md bg-muted/50 p-2 text-xs text-muted-foreground">
                      {interview.feedback}
                    </p>
                  )}

                  {completingId === interview.id ? (
                    <div className="mt-2 flex flex-col gap-2">
                      <Textarea
                        placeholder="Feedback (optional)"
                        rows={2}
                        value={feedback}
                        onChange={(e) => setFeedback(e.target.value)}
                      />
                      <div className="flex gap-2">
                        <Button
                          size="sm"
                          onClick={() => handleStatusChange(interview, "COMPLETED")}
                          disabled={statusMutation.isPending}
                        >
                          Confirm Completed
                        </Button>
                        <Button
                          size="sm"
                          variant="outline"
                          onClick={() => setCompletingId(null)}
                        >
                          Cancel
                        </Button>
                      </div>
                    </div>
                  ) : (
                    (nextStatuses.length > 0 || canReschedule) && (
                      <div className="mt-2 flex flex-wrap gap-2">
                        {nextStatuses.includes("COMPLETED") && (
                          <Button size="sm" variant="outline" onClick={() => setCompletingId(interview.id)}>
                            Mark Completed
                          </Button>
                        )}
                        {nextStatuses.includes("CANCELLED") && (
                          <Button
                            size="sm"
                            variant="destructive"
                            disabled={statusMutation.isPending}
                            onClick={() => handleStatusChange(interview, "CANCELLED")}
                          >
                            Cancel Interview
                          </Button>
                        )}
                        {canReschedule && (
                          <Button size="sm" variant="ghost" onClick={() => setEditingInterview(interview)}>
                            Reschedule
                          </Button>
                        )}
                      </div>
                    )
                  )}
                </div>
              );
            })
          ) : (
            <p className="rounded-lg border border-dashed border-border p-4 text-center text-sm text-muted-foreground">
              No interviews scheduled yet.
            </p>
          )}
        </div>

        <form onSubmit={handleSubmit(onSubmit)} className="flex flex-col gap-3 border-t border-border px-4 pt-4">
          <div className="flex items-center justify-between">
            <h3 className="text-sm font-semibold">
              {editingInterview ? "Reschedule interview" : "Schedule a new interview"}
            </h3>
            {editingInterview && (
              <Button type="button" size="xs" variant="ghost" onClick={() => setEditingInterview(null)}>
                Cancel edit
              </Button>
            )}
          </div>

          <div className="flex flex-col gap-1.5">
            <Label htmlFor="scheduledAt">Date &amp; time</Label>
            <Input
              id="scheduledAt"
              type="datetime-local"
              {...register("scheduledAt", { required: true })}
            />
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div className="flex flex-col gap-1.5">
              <Label htmlFor="durationMinutes">Duration (min)</Label>
              <Input
                id="durationMinutes"
                type="number"
                min={1}
                {...register("durationMinutes", { required: true })}
              />
            </div>
            <div className="flex flex-col gap-1.5">
              <Label htmlFor="mode">Mode</Label>
              <Controller
                control={control}
                name="mode"
                render={({ field }) => (
                  <Select value={field.value} onValueChange={field.onChange}>
                    <SelectTrigger id="mode" className="w-full">
                      <SelectValue placeholder="Mode" />
                    </SelectTrigger>
                    <SelectContent>
                      <SelectItem value="ONSITE">Onsite</SelectItem>
                      <SelectItem value="VIDEO">Video</SelectItem>
                      <SelectItem value="PHONE">Phone</SelectItem>
                    </SelectContent>
                  </Select>
                )}
              />
            </div>
          </div>

          {mode === "ONSITE" && (
            <div className="flex flex-col gap-1.5">
              <Label htmlFor="location">Location</Label>
              <Input id="location" placeholder="Campus address / room" {...register("location")} />
            </div>
          )}
          {mode === "VIDEO" && (
            <div className="flex flex-col gap-1.5">
              <Label htmlFor="meetingLink">Meeting link</Label>
              <Input id="meetingLink" placeholder="https://…" {...register("meetingLink")} />
            </div>
          )}

          <div className="flex flex-col gap-1.5">
            <Label htmlFor="interviewerUserIds">Interviewer user IDs (comma-separated)</Label>
            <Input
              id="interviewerUserIds"
              placeholder="uuid, uuid, …"
              {...register("interviewerUserIds")}
            />
          </div>

          <SheetFooter className="px-0">
            <Button type="submit" disabled={isSubmitting}>
              {editingInterview ? "Save reschedule" : "Schedule interview"}
            </Button>
          </SheetFooter>
        </form>
      </SheetContent>
    </Sheet>
  );
}
