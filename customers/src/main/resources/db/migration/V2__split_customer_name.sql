-- First and last name as separate columns (API v2).
-- Customers onboarded before this migration only have full_name. A full name
-- cannot be split reliably ("Ana Sofía Ruiz Hernández"), so their first_name
-- and last_name stay NULL until the customer provides them.
-- full_name stays: API v1 still reads and writes it, and v2 derives it.
ALTER TABLE customers
    ADD COLUMN first_name text,
    ADD COLUMN last_name  text,
    ADD CONSTRAINT customers_split_name_complete
        CHECK ((first_name IS NULL) = (last_name IS NULL));
