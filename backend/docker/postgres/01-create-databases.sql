-- Local development only: one database and one owner per microservice.
-- No service can read another service's tables. Production uses separate credentials from environment variables.
CREATE USER identity WITH PASSWORD 'identity';
CREATE DATABASE identity OWNER identity;

CREATE USER lab WITH PASSWORD 'lab';
CREATE DATABASE lab OWNER lab;

CREATE USER records WITH PASSWORD 'records';
CREATE DATABASE records OWNER records;

CREATE USER consent WITH PASSWORD 'consent';
CREATE DATABASE consent OWNER consent;

CREATE USER booking WITH PASSWORD 'booking';
CREATE DATABASE booking OWNER booking;

-- Keep services out of each other's databases.
REVOKE CONNECT ON DATABASE identity, lab, records, consent, booking FROM PUBLIC;
GRANT CONNECT ON DATABASE identity TO identity;
GRANT CONNECT ON DATABASE lab TO lab;
GRANT CONNECT ON DATABASE records TO records;
GRANT CONNECT ON DATABASE consent TO consent;
GRANT CONNECT ON DATABASE booking TO booking;
