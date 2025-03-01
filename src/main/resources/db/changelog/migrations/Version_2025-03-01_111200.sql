--liquibase formatted sql
--changeset annotation:add-audit-columns
-- Add audit columns to loans table
ALTER TABLE
    loans ADD COLUMN created_by VARCHAR(255),
    ADD COLUMN created_on TIMESTAMP,
    ADD COLUMN last_modified_by VARCHAR(255),
    ADD COLUMN last_modified_on TIMESTAMP;

-- Add audit columns to loan_charges table
ALTER TABLE
    loan_charges ADD COLUMN created_by VARCHAR(255),
    ADD COLUMN created_on TIMESTAMP,
    ADD COLUMN last_modified_by VARCHAR(255),
    ADD COLUMN last_modified_on TIMESTAMP;

-- Add audit columns to loan_repayment table
ALTER TABLE
    loan_repayment ADD COLUMN created_by VARCHAR(255),
    ADD COLUMN created_on TIMESTAMP,
    ADD COLUMN last_modified_by VARCHAR(255),
    ADD COLUMN last_modified_on TIMESTAMP;

-- Add audit columns to loan_offers table
ALTER TABLE
    loan_offers ADD COLUMN created_by VARCHAR(255),
    ADD COLUMN created_on TIMESTAMP,
    ADD COLUMN last_modified_by VARCHAR(255),
    ADD COLUMN last_modified_on TIMESTAMP;

-- Add missing audit columns to interest_calculation_records table
ALTER TABLE
    interest_calculation_records ADD COLUMN created_by VARCHAR(255),
    ADD COLUMN last_modified_by VARCHAR(255),
    ADD COLUMN last_modified_on TIMESTAMP;

-- Rename created_at to created_on in interest_calculation_records table to match Auditable class
ALTER TABLE
    interest_calculation_records RENAME COLUMN created_at TO created_on;

-- Rename created_at to created_on in loan_transactions table to match Auditable class
ALTER TABLE
    loan_transactions RENAME COLUMN created_at TO created_on;

-- Rename last_modified_at to last_modified_on in loan_transactions table to match Auditable class
ALTER TABLE
    loan_transactions RENAME COLUMN last_modified_at TO last_modified_on;

-- Set default values for existing records
UPDATE
    loans
SET
    created_by = 'annotation',
    created_on = CURRENT_TIMESTAMP,
    last_modified_by = 'annotation',
    last_modified_on = CURRENT_TIMESTAMP;

UPDATE
    loan_charges
SET
    created_by = 'annotation',
    created_on = CURRENT_TIMESTAMP,
    last_modified_by = 'annotation',
    last_modified_on = CURRENT_TIMESTAMP;

UPDATE
    loan_repayment
SET
    created_by = 'annotation',
    created_on = CURRENT_TIMESTAMP,
    last_modified_by = 'annotation',
    last_modified_on = CURRENT_TIMESTAMP;

UPDATE
    loan_offers
SET
    created_by = 'annotation',
    created_on = CURRENT_TIMESTAMP,
    last_modified_by = 'annotation',
    last_modified_on = CURRENT_TIMESTAMP;

UPDATE
    interest_calculation_records
SET
    created_by = 'annotation',
    last_modified_by = 'annotation',
    last_modified_on = CURRENT_TIMESTAMP;
