--liquibase formatted sql
--changeset annotation:update-date-columns-to-timestamp
-- Update loan_repayment table to use TIMESTAMP for date columns
ALTER TABLE
    loan_repayment ALTER COLUMN due_date TYPE TIMESTAMP WITH TIME ZONE,
    ALTER COLUMN paid_date TYPE TIMESTAMP WITH TIME ZONE;

-- Update loan_transactions table to use TIMESTAMP WITH TIME ZONE for transaction_date
ALTER TABLE
    loan_transactions ALTER COLUMN transaction_date TYPE TIMESTAMP WITH TIME ZONE;

-- Update interest_calculation_records table to use TIMESTAMP WITH TIME ZONE for date columns
ALTER TABLE
    interest_calculation_records ALTER COLUMN calculation_date TYPE TIMESTAMP WITH TIME ZONE,
    ALTER COLUMN from_date TYPE TIMESTAMP WITH TIME ZONE,
    ALTER COLUMN to_date TYPE TIMESTAMP WITH TIME ZONE;
