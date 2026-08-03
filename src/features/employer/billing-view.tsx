"use client";

import { useState } from "react";
import { toast } from "sonner";

import { AppTopbar } from "@/components/shared/app-topbar";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import {
  Dialog,
  DialogClose,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from "@/components/ui/dialog";
import { Label } from "@/components/ui/label";
import { Skeleton } from "@/components/ui/skeleton";
import { Textarea } from "@/components/ui/textarea";
import { getErrorMessage } from "@/lib/api-client";
import type { ApiSubscriptionPlan, ApiSubscriptionStatus } from "@/lib/api-types";
import { cn } from "@/lib/utils";
import { useAppSelector } from "@/store/hooks";
import {
  useCancelSubscriptionMutation,
  useInstitutionSubscriptionQuery,
  useSubscribeMutation,
  useSubscriptionPlansQuery,
} from "./api";

/** Mirrors SubscriptionService.LIVE_STATUSES exactly — the same three
 *  statuses the backend's own partial unique index treats as "one live
 *  subscription per institution". */
const LIVE_STATUSES: ApiSubscriptionStatus[] = ["TRIALING", "ACTIVE", "PAST_DUE"];

const STATUS_LABEL: Record<ApiSubscriptionStatus, string> = {
  TRIALING: "Trialing",
  ACTIVE: "Active",
  PAST_DUE: "Past Due",
  CANCELLED: "Cancelled",
};

const STATUS_TONE: Record<ApiSubscriptionStatus, string> = {
  TRIALING: "bg-warning-soft text-warning",
  ACTIVE: "bg-success-soft text-success",
  PAST_DUE: "bg-critical-soft text-critical",
  CANCELLED: "bg-muted text-muted-foreground",
};

function SubscriptionStatusPill({ status }: { status: ApiSubscriptionStatus }) {
  return (
    <span
      className={cn(
        "inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-semibold",
        STATUS_TONE[status]
      )}
    >
      {STATUS_LABEL[status]}
    </span>
  );
}

function formatMoney(minorUnits: number, currency: string): string {
  const amount = minorUnits / 100;
  const symbol = currency === "INR" ? "₹" : `${currency} `;
  return `${symbol}${amount.toFixed(2)}`;
}

function formatDate(iso: string | null): string {
  if (!iso) return "—";
  return new Date(iso).toLocaleDateString("en-IN", { year: "numeric", month: "short", day: "numeric" });
}

function formatLimit(max: number | null): string {
  return max == null ? "Unlimited" : `Up to ${max}`;
}

export function BillingView() {
  const user = useAppSelector((s) => s.auth.user);
  const institutionId = user?.institutionId ?? null;

  const { data: plans, isLoading: plansLoading } = useSubscriptionPlansQuery();
  const { data: subscription, isLoading: subscriptionLoading } = useInstitutionSubscriptionQuery(institutionId);
  const subscribeMutation = useSubscribeMutation(institutionId);
  const cancelMutation = useCancelSubscriptionMutation(institutionId);

  const [confirmPlan, setConfirmPlan] = useState<ApiSubscriptionPlan | null>(null);
  const [cancelOpen, setCancelOpen] = useState(false);
  const [cancelReason, setCancelReason] = useState("");

  const hasLiveSubscription = !!subscription && LIVE_STATUSES.includes(subscription.status);

  async function handleSubscribe() {
    if (!confirmPlan) return;
    try {
      const result = await subscribeMutation.mutateAsync(confirmPlan.id);
      toast.success(`Subscribed to ${confirmPlan.name} — status: ${STATUS_LABEL[result.status]}`);
      setConfirmPlan(null);
    } catch (error) {
      toast.error(getErrorMessage(error, "Couldn't create subscription. Please try again."));
    }
  }

  async function handleCancel() {
    if (!cancelReason.trim()) {
      toast.error("Please provide a cancellation reason");
      return;
    }
    try {
      await cancelMutation.mutateAsync(cancelReason);
      toast.success("Subscription cancelled");
      setCancelOpen(false);
      setCancelReason("");
    } catch (error) {
      toast.error(getErrorMessage(error, "Couldn't cancel subscription. Please try again."));
    }
  }

  return (
    <>
      <AppTopbar title="Billing" portal="employer" />
      <div className="mx-auto flex max-w-5xl flex-col gap-6 p-4 md:p-8">
        <Card className="gap-0 overflow-hidden p-0">
          <div className="border-b border-border px-5 py-3">
            <h2 className="font-serif font-semibold">Current Subscription</h2>
          </div>
          <div className="p-5">
            {subscriptionLoading ? (
              <Skeleton className="h-20 rounded-md" />
            ) : subscription ? (
              <div className="flex flex-col gap-4">
                <div className="flex items-start justify-between gap-4">
                  <div>
                    <p className="text-lg font-semibold">{subscription.planName}</p>
                    <div className="mt-1">
                      <SubscriptionStatusPill status={subscription.status} />
                    </div>
                  </div>
                  {hasLiveSubscription && (
                    <Dialog open={cancelOpen} onOpenChange={setCancelOpen}>
                      <DialogTrigger render={<Button variant="destructive" size="sm" />}>
                        Cancel subscription
                      </DialogTrigger>
                      <DialogContent>
                        <DialogHeader>
                          <DialogTitle>Cancel subscription</DialogTitle>
                          <DialogDescription>
                            This ends your {subscription.planName} plan immediately. Please tell us why.
                          </DialogDescription>
                        </DialogHeader>
                        <div className="flex flex-col gap-1.5">
                          <Label htmlFor="cancelReason">Reason</Label>
                          <Textarea
                            id="cancelReason"
                            rows={3}
                            placeholder="e.g. switching plans, no longer hiring…"
                            value={cancelReason}
                            onChange={(e) => setCancelReason(e.target.value)}
                          />
                        </div>
                        <DialogFooter>
                          <DialogClose render={<Button variant="outline" />}>Keep subscription</DialogClose>
                          <Button
                            variant="destructive"
                            onClick={handleCancel}
                            disabled={cancelMutation.isPending}
                          >
                            {cancelMutation.isPending ? "Cancelling…" : "Confirm cancellation"}
                          </Button>
                        </DialogFooter>
                      </DialogContent>
                    </Dialog>
                  )}
                </div>
                <div className="grid grid-cols-2 gap-3 text-sm md:grid-cols-4">
                  <div>
                    <p className="text-xs text-muted-foreground">Current period start</p>
                    <p className="font-mono">{formatDate(subscription.currentPeriodStart)}</p>
                  </div>
                  <div>
                    <p className="text-xs text-muted-foreground">Current period end</p>
                    <p className="font-mono">{formatDate(subscription.currentPeriodEnd)}</p>
                  </div>
                </div>
                {subscription.status === "CANCELLED" && subscription.cancelReason && (
                  <p className="text-sm text-muted-foreground">Cancelled: {subscription.cancelReason}</p>
                )}
              </div>
            ) : (
              <p className="text-sm text-muted-foreground">
                You don&apos;t have an active subscription yet — choose a plan below.
              </p>
            )}
          </div>
        </Card>

        <div className="flex flex-col gap-3">
          <h2 className="font-serif font-semibold">Available Plans</h2>
          {plansLoading ? (
            <div className="grid gap-3 md:grid-cols-3">
              {Array.from({ length: 3 }).map((_, i) => (
                <Skeleton key={i} className="h-56 rounded-xl" />
              ))}
            </div>
          ) : plans && plans.length > 0 ? (
            <div className="grid gap-3 md:grid-cols-3">
              {plans.map((plan) => (
                <Card key={plan.id} className="gap-3 p-5">
                  <div>
                    <p className="text-xs font-semibold uppercase tracking-wide text-muted-foreground">
                      {plan.tier}
                    </p>
                    <h3 className="font-serif text-lg font-bold">{plan.name}</h3>
                  </div>
                  <div>
                    <p className="text-2xl font-bold tabular-nums">
                      {formatMoney(plan.priceMonthlyMinorUnits, plan.currency)}
                      <span className="text-sm font-normal text-muted-foreground">/mo</span>
                    </p>
                    <p className="text-xs text-muted-foreground">
                      or {formatMoney(plan.priceAnnualMinorUnits, plan.currency)}/yr
                    </p>
                  </div>
                  <ul className="flex flex-col gap-1 text-sm text-muted-foreground">
                    <li>{formatLimit(plan.maxActiveRequisitions)} active requisitions</li>
                    <li>{formatLimit(plan.maxRecruiterSeats)} recruiter seats</li>
                  </ul>
                  {hasLiveSubscription ? (
                    <p className="text-xs text-muted-foreground">Cancel your current plan to switch</p>
                  ) : (
                    <Button onClick={() => setConfirmPlan(plan)} disabled={!plan.isActive}>
                      Subscribe
                    </Button>
                  )}
                </Card>
              ))}
            </div>
          ) : (
            <p className="text-sm text-muted-foreground">No subscription plans are available right now.</p>
          )}
        </div>

        <p className="text-center text-xs text-muted-foreground">
          Real payment collection requires Razorpay checkout integration with live API keys — not available
          in this environment. Subscribing here creates the real subscription record and shows its actual
          status rather than simulating a payment flow.
        </p>
      </div>

      <Dialog open={!!confirmPlan} onOpenChange={(open) => !open && setConfirmPlan(null)}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Subscribe to {confirmPlan?.name}</DialogTitle>
            <DialogDescription>
              {confirmPlan &&
                `${formatMoney(confirmPlan.priceMonthlyMinorUnits, confirmPlan.currency)}/mo — confirm to continue.`}
            </DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <DialogClose render={<Button variant="outline" />}>Cancel</DialogClose>
            <Button onClick={handleSubscribe} disabled={subscribeMutation.isPending}>
              {subscribeMutation.isPending ? "Subscribing…" : "Confirm subscription"}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </>
  );
}
