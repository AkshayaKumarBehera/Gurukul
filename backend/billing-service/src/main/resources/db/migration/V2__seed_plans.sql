-- Seed a small set of sample subscription plans so the Employer Billing UI
-- has real data to render against — there's no create-plan endpoint in this
-- pass since plans are operator-managed reference data, the same judgment
-- call as hiring-service's V2__seed_job_titles.sql for the job-title
-- taxonomy. razorpay_plan_id is left NULL (no live Razorpay Plan resource
-- exists in this environment); subscribe() falls back to the local plan id
-- in that case, per SubscriptionService.subscribe's own comment.

INSERT INTO billing.subscription_plans
    (id, name, tier, price_monthly_minor_units, price_annual_minor_units, currency, max_active_requisitions, max_recruiter_seats, feature_flags, is_active) VALUES
    ('b0000000-0000-0000-0000-000000000001', 'Starter', 'STARTER', 499900, 4999900, 'INR', 3, 1, 'basic_search,email_support', true),
    ('b0000000-0000-0000-0000-000000000002', 'Growth', 'GROWTH', 1499900, 14999900, 'INR', 15, 5, 'basic_search,priority_support,verification_fast_track', true),
    ('b0000000-0000-0000-0000-000000000003', 'Enterprise', 'ENTERPRISE', 4999900, 49999900, 'INR', NULL, NULL, 'basic_search,priority_support,verification_fast_track,dedicated_account_manager', true);
