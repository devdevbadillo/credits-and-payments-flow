-- Database and role of the credits service (ADR-006).
\getenv credits_password CREDITS_DB_PASSWORD

CREATE ROLE credits_app LOGIN PASSWORD :'credits_password' CONNECTION LIMIT 20;
ALTER ROLE credits_app SET statement_timeout = '5s';

CREATE DATABASE credits OWNER credits_app;
REVOKE CONNECT, TEMPORARY ON DATABASE credits FROM PUBLIC;
