CREATE TABLE IF NOT EXISTS underwriting_decisions (
    application_id VARCHAR(32) PRIMARY KEY,
    submitted_by VARCHAR(100) NOT NULL,
    borrower_name VARCHAR(150) NOT NULL,
    borrower_email VARCHAR(150) NOT NULL,
    loan_amount NUMERIC(15, 2) NOT NULL,
    property_value NUMERIC(15, 2) NOT NULL,
    annual_income NUMERIC(15, 2) NOT NULL,
    monthly_debt NUMERIC(15, 2) NOT NULL,
    dti_ratio NUMERIC(6, 4) NOT NULL,
    ltv_ratio NUMERIC(6, 4) NOT NULL,
    credit_risk_score INT NOT NULL,
    risk_tier VARCHAR(20) NOT NULL,
    decision_status VARCHAR(30) NOT NULL,
    decision_reasons TEXT NOT NULL,
    document_count INT NOT NULL DEFAULT 0,
    submitted_at TIMESTAMPTZ NOT NULL,
    evaluated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_underwriting_tier_evaluated
    ON underwriting_decisions (risk_tier, evaluated_at DESC);

CREATE INDEX IF NOT EXISTS idx_underwriting_borrower_email
    ON underwriting_decisions (borrower_email, evaluated_at DESC);