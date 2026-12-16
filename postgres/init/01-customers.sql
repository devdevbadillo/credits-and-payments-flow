-- Database and role for the customers service (see ADR-006).

\set ON_ERROR_STOP on
\getenv customers_password CUSTOMERS_DB_PASSWORD

-- One role per service, capped so it cannot take the connections of others.
CREATE ROLE customers_app LOGIN PASSWORD :'customers_password' CONNECTION LIMIT 20;

ALTER ROLE customers_app SET statement_timeout = '5s';

-- One database per service, owned by its role.
CREATE DATABASE customers OWNER customers_app;

REVOKE CONNECT, TEMPORARY ON DATABASE customers FROM PUBLIC;
