-- Closes a real multi-tenancy gap found while wiring the frontend to this
-- API: an INSTITUTION_ADMIN had no recorded link to the institution they
-- administer, so every institution-scoped endpoint had to trust a path
-- parameter blindly. This column, set once at signup (see AuthService),
-- lets those endpoints check the caller's own institution instead.

ALTER TABLE iam.users ADD COLUMN institution_id uuid REFERENCES core.institutions(id);

CREATE INDEX ix_users_institution ON iam.users (institution_id) WHERE institution_id IS NOT NULL;
