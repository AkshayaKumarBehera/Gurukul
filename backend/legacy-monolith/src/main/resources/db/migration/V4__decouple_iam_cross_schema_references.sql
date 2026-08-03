-- Phase 0 of an eventual identity-service extraction: remove
-- every hard foreign key from another schema into iam.users, so the iam
-- schema can move to its own database later without a cross-database
-- constraint (or a cross-database Hibernate join, already removed at the
-- entity level in this same change) breaking. The columns stay as plain
-- UUIDs — validated at the application layer, or simply trusted from the
-- caller's JWT, instead of enforced by the database.

-- talent.candidate_profiles previously had no display fields of its own and
-- read the candidate's name/email through a live @OneToOne to iam.users on
-- every request; denormalize them once here so ProfileResponse/
-- ApplicationResponse never need that join again.
ALTER TABLE talent.candidate_profiles ADD COLUMN full_name varchar(150);
ALTER TABLE talent.candidate_profiles ADD COLUMN email varchar(255);

UPDATE talent.candidate_profiles cp
SET full_name = u.full_name, email = u.email
FROM iam.users u
WHERE cp.user_id = u.id;

ALTER TABLE talent.candidate_profiles ALTER COLUMN full_name SET NOT NULL;
ALTER TABLE talent.candidate_profiles ALTER COLUMN email SET NOT NULL;

ALTER TABLE talent.candidate_profiles DROP CONSTRAINT candidate_profiles_user_id_fkey;

-- hiring.requisitions.created_by is never read back for display anywhere,
-- so there's nothing to denormalize — just drop the constraint.
ALTER TABLE hiring.requisitions DROP CONSTRAINT requisitions_created_by_fkey;

-- The reverse direction (iam.users -> core.institutions, added in V3) is
-- the same class of problem: iam shouldn't have a hard DB dependency on
-- core either, for the same future-split reason.
ALTER TABLE iam.users DROP CONSTRAINT users_institution_id_fkey;
