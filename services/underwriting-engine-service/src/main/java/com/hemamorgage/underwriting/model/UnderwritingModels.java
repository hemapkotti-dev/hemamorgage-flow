package com.hemamorgage.underwriting.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class UnderwritingModels {

    private UnderwritingModels() {}

    public record LoanApplicationSubmittedEvent(
            String applicationId,
            String submittedBy,
            String borrowerName,
            String borrowerEmail,
            BigDecimal loanAmount,
            BigDecimal propertyValue,
            BigDecimal annualIncome,
            BigDecimal monthlyDebt,
            List<String> documentKeys,
            Instant submittedAt
    ) {}

    public record RuleCheckResult(
            String ruleName,
            boolean passed,
            BigDecimal metricValue,
            String note
    ) {}

    public record PortfolioAnalyticsSummary(
            long totalApplications,
            BigDecimal totalApprovedVolume,
            double averageDtiPercent,
            Map<String, Long> countByDecisionStatus,
            Map<String, List<String>> applicationIdsByRiskTier
    ) {}

    public record RankedLoanProjection(
            String applicationId,
            String borrowerName,
            String riskTier,
            String decisionStatus,
            BigDecimal loanAmount,
            BigDecimal dtiRatio,
            BigDecimal ltvRatio,
            long tierLoanRank,
            BigDecimal tierAvgLoanAmount,
            BigDecimal previousBorrowerLoanAmount
    ) {}
}