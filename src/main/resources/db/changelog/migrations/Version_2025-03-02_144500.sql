-- Add fee_application_method column to loan_charges table
ALTER TABLE
    loan_charges ADD COLUMN fee_application_method VARCHAR(50);

-- Set default value for existing records
UPDATE
    loan_charges
SET
    fee_application_method = 'SEPARATE_PAYMENT'
WHERE
    fee_application_method IS NULL;
