--liquibase formatted sql
--changeset annotation:initial-schema
-- Loans table
CREATE
    TABLE
        loans(
            id UUID PRIMARY KEY,
            account_number VARCHAR(255) NOT NULL,
            customer_id UUID NOT NULL,
            product_id UUID NOT NULL,
            principal DECIMAL(
                19,
                6
            ) NOT NULL,
            interest_rate DECIMAL(
                19,
                6
            ) NOT NULL,
            term_in_days INTEGER NOT NULL,
            disbursement_date DATE NOT NULL,
            maturity_date DATE NOT NULL,
            status VARCHAR(50) NOT NULL,
            outstanding_principal DECIMAL(
                19,
                6
            ) NOT NULL,
            outstanding_interest DECIMAL(
                19,
                6
            ) NOT NULL,
            outstanding_fees DECIMAL(
                19,
                6
            ) NOT NULL DEFAULT 0,
            outstanding_penalties DECIMAL(
                19,
                6
            ) NOT NULL DEFAULT 0,
            total_outstanding DECIMAL(
                19,
                6
            ) NOT NULL,
            next_payment_due_date DATE,
            completed_installments INTEGER NOT NULL,
            remaining_installments INTEGER NOT NULL,
            interest_calculation_frequency VARCHAR(20),
            interest_calculation_method VARCHAR(50),
            amortization_method VARCHAR(50),
            schedule_adjustment_strategy VARCHAR(50),
            payment_allocation_strategy VARCHAR(50) DEFAULT 'DEFAULT',
            last_interest_calculation_date DATE,
            needs_schedule_evaluation BOOLEAN NOT NULL DEFAULT FALSE,
            current_schedule_version INTEGER,
            version BIGINT NOT NULL
        );

-- Loan charges table
CREATE
    TABLE
        loan_charges(
            id UUID PRIMARY KEY,
            loan_id UUID NOT NULL REFERENCES loans(id),
            name VARCHAR(255) NOT NULL,
            charge_time VARCHAR(50) NOT NULL,
            calculation_method VARCHAR(100) NOT NULL,
            amount DECIMAL(
                19,
                6
            ),
            percentage DECIMAL(
                5,
                2
            ),
            paid BOOLEAN NOT NULL,
            waived BOOLEAN NOT NULL
        );

-- Repayment schedule table
CREATE
    TABLE
        loan_repayment(
            id UUID PRIMARY KEY,
            loan_id UUID NOT NULL REFERENCES loans(id),
            installment_number INTEGER,
            due_date DATE NOT NULL,
            principal_amount DECIMAL(
                19,
                6
            ) NOT NULL,
            interest_amount DECIMAL(
                19,
                6
            ) NOT NULL,
            fee_amount DECIMAL(
                19,
                6
            ) NOT NULL DEFAULT 0,
            penalty_amount DECIMAL(
                19,
                6
            ) NOT NULL DEFAULT 0,
            total_amount DECIMAL(
                19,
                6
            ) NOT NULL,
            paid_amount DECIMAL(
                19,
                6
            ) NOT NULL DEFAULT 0,
            paid_date DATE,
            principal_paid DECIMAL(
                19,
                6
            ) NOT NULL DEFAULT 0,
            interest_paid DECIMAL(
                19,
                6
            ) NOT NULL DEFAULT 0,
            fees_paid DECIMAL(
                19,
                6
            ) NOT NULL DEFAULT 0,
            penalties_paid DECIMAL(
                19,
                6
            ) NOT NULL DEFAULT 0,
            status VARCHAR(50) NOT NULL,
            outstanding_amount DECIMAL(
                19,
                6
            )
        );

-- Loan transactions table
CREATE
    TABLE
        loan_transactions(
            id UUID PRIMARY KEY,
            loan_id UUID NOT NULL REFERENCES loans(id),
            transaction_date DATE NOT NULL,
            transaction_type VARCHAR(50) NOT NULL,
            amount DECIMAL(
                19,
                6
            ) NOT NULL,
            principal_portion DECIMAL(
                19,
                6
            ) NOT NULL DEFAULT 0,
            interest_portion DECIMAL(
                19,
                6
            ) NOT NULL DEFAULT 0,
            fee_portion DECIMAL(
                19,
                6
            ) NOT NULL DEFAULT 0,
            penalty_portion DECIMAL(
                19,
                6
            ) NOT NULL DEFAULT 0,
            outstanding_principal DECIMAL(
                19,
                6
            ) NOT NULL,
            outstanding_interest DECIMAL(
                19,
                6
            ) NOT NULL,
            outstanding_fees DECIMAL(
                19,
                6
            ) NOT NULL DEFAULT 0,
            outstanding_penalties DECIMAL(
                19,
                6
            ) NOT NULL DEFAULT 0,
            reversed BOOLEAN NOT NULL DEFAULT FALSE,
            reversal_transaction_id UUID,
            notes VARCHAR(500),
            created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
            created_by VARCHAR(100) NOT NULL DEFAULT 'SYSTEM',
            last_modified_at TIMESTAMP,
            last_modified_by VARCHAR(100)
        );

-- Loan transaction affected repayment schedule table
CREATE
    TABLE
        loan_transaction_affected_repayments(
            id UUID PRIMARY KEY,
            transaction_id UUID NOT NULL REFERENCES loan_transactions(id),
            repayment_id UUID NOT NULL REFERENCES loan_repayment(id)
        );

-- Loan offers table
CREATE
    TABLE
        loan_offers(
            id UUID PRIMARY KEY,
            customer_id UUID NOT NULL,
            product_id UUID NOT NULL,
            product_description VARCHAR(150),
            status VARCHAR(20) NOT NULL,
            principal_amount DECIMAL(
                19,
                6
            ) NOT NULL,
            total_cost DECIMAL(
                19,
                6
            ) NOT NULL,
            total_interest DECIMAL(
                19,
                6
            ) NOT NULL,
            total_fees DECIMAL(
                19,
                6
            ) NOT NULL,
            repayment_amount DECIMAL(
                19,
                6
            ) NOT NULL,
            number_of_installments INTEGER NOT NULL,
            payment_frequency VARCHAR(50) NOT NULL,
            interest_rate VARCHAR(20) NOT NULL,
            service_fee VARCHAR(20) NOT NULL,
            payment_start_date DATE NOT NULL,
            created_date DATE NOT NULL,
            expiry_date DATE NOT NULL,
            loan_id UUID,
            product_name VARCHAR(100) NOT NULL,
            version BIGINT NOT NULL
        );

-- Interest calculation records table
CREATE
    TABLE
        interest_calculation_records(
            id UUID PRIMARY KEY,
            loan_id UUID NOT NULL REFERENCES loans(id),
            calculation_date DATE NOT NULL,
            from_date DATE NOT NULL,
            to_date DATE NOT NULL,
            principal_amount DECIMAL(
                19,
                6
            ) NOT NULL,
            interest_rate DECIMAL(
                19,
                6
            ) NOT NULL,
            interest_amount DECIMAL(
                19,
                6
            ) NOT NULL,
            calculation_method VARCHAR(50) NOT NULL,
            posted BOOLEAN NOT NULL DEFAULT FALSE,
            transaction_id UUID,
            created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        );

-- Scheduled tasks table
CREATE
    TABLE
        scheduled_tasks(
            task_name TEXT NOT NULL,
            task_instance TEXT NOT NULL,
            task_data BYTEA,
            execution_time TIMESTAMP WITH TIME ZONE NOT NULL,
            picked BOOLEAN NOT NULL,
            picked_by TEXT,
            last_success TIMESTAMP WITH TIME ZONE,
            last_failure TIMESTAMP WITH TIME ZONE,
            consecutive_failures INTEGER,
            last_heartbeat TIMESTAMP WITH TIME ZONE,
            version BIGINT NOT NULL,
            priority SMALLINT,
            PRIMARY KEY(
                task_name,
                task_instance
            )
        );

-- Create indexes for performance
CREATE
    INDEX idx_loan_charges_loan_id ON
    loan_charges(loan_id);

CREATE
    INDEX idx_loan_repayment_schedule_loan_id ON
    loan_repayment(loan_id);

CREATE
    INDEX idx_loan_repayment_schedule_due_date ON
    loan_repayment(due_date);

CREATE
    INDEX idx_loan_repayment_schedule_status ON
    loan_repayment(status);

CREATE
    INDEX idx_loan_transactions_loan_id ON
    loan_transactions(loan_id);

CREATE
    INDEX idx_loan_transactions_transaction_date ON
    loan_transactions(transaction_date);

CREATE
    INDEX idx_loan_transactions_transaction_type ON
    loan_transactions(transaction_type);

CREATE
    INDEX idx_loan_transactions_reversed ON
    loan_transactions(reversed);

CREATE
    INDEX idx_loan_offers_customer_id ON
    loan_offers(customer_id);

CREATE
    INDEX idx_loan_offers_customer_status ON
    loan_offers(
        customer_id,
        status
    );

CREATE
    INDEX idx_loan_offers_loan_id ON
    loan_offers(loan_id);

CREATE
    INDEX idx_interest_calculation_loan_id ON
    interest_calculation_records(loan_id);

CREATE
    INDEX idx_interest_calculation_date ON
    interest_calculation_records(calculation_date);

CREATE
    INDEX idx_interest_calculation_posted ON
    interest_calculation_records(posted);

CREATE
    INDEX last_heartbeat_idx ON
    scheduled_tasks(last_heartbeat);

CREATE
    INDEX priority_execution_time_idx ON
    scheduled_tasks(
        priority DESC,
        execution_time
    );

CREATE
    INDEX execution_time_idx ON
    scheduled_tasks(
        execution_time,
        priority DESC
    );
