package com.hemamorgage.underwriting.repository;

import com.hemamorgage.underwriting.entity.UnderwritingDecisionEntity;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface UnderwritingDecisionRepository extends JpaRepository<UnderwritingDecisionEntity, String> {

    interface RankedLoanRow {
        String getApplicationId();
        String getBorrowerName();
        String getRiskTier();
        String getDecisionStatus();
        BigDecimal getLoanAmount();
        BigDecimal getDtiRatio();
        BigDecimal getLtvRatio();
        Long getTierLoanRank();
        BigDecimal getTierAvgLoanAmount();
        BigDecimal getPreviousBorrowerLoanAmount();
    }

    @Query(value = """
            SELECT
                application_id AS applicationId,
                borrower_name AS borrowerName,
                risk_tier AS riskTier,
                decision_status AS decisionStatus,
                loan_amount AS loanAmount,
                dti_ratio AS dtiRatio,
                ltv_ratio AS ltvRatio,
                RANK() OVER (
                    PARTITION BY risk_tier
                    ORDER BY loan_amount DESC
                ) AS tierLoanRank,
                ROUND(AVG(loan_amount) OVER (
                    PARTITION BY risk_tier
                ), 2) AS tierAvgLoanAmount,
                LAG(loan_amount) OVER (
                    PARTITION BY borrower_email
                    ORDER BY evaluated_at ASC
                ) AS previousBorrowerLoanAmount
            FROM underwriting_decisions
            ORDER BY evaluated_at DESC
            """, nativeQuery = true)
    List<RankedLoanRow> findAllWithWindowAnalytics();
}