-- Runs once, only on a brand-new postgres data volume (docker-entrypoint-initdb.d
-- convention) — one Postgres container, four logical databases, real
-- per-service isolation without four container's worth of overhead. Each
-- service's own Flyway migrations create their own schema/tables inside
-- their database from there.
CREATE DATABASE identity_db;
CREATE DATABASE core_db;
CREATE DATABASE hiring_db;
CREATE DATABASE talent_db;
CREATE DATABASE comms_db;
CREATE DATABASE verification_db;
CREATE DATABASE billing_db;
