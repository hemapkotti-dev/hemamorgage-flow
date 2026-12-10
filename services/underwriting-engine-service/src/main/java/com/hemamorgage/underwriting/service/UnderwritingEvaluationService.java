package com.hemamorgage.underwriting.service;

import com.hemamorgage.underwriting.entity.UnderwritingDecisionEntity;
import com.hemamorgage.underwriting.model.UnderwritingModels.LoanApplicationSubmittedEvent;
import com.hemamorgage.underwriting.model.UnderwritingModels.PortfolioAnalyticsSummary;
import com.hemamorgage.underwriting.model.UnderwritingModels.RankedLoanProjection;
import com.hemamorgage.underwriting.model.UnderwritingModels.RuleCheckResult;
import com.hemamorgage.underwriting.repository.UnderwritingDecisionRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UnderwritingEvaluationService {

    private static final Logger log = LoggerFactory.getLogger(UnderwritingEvaluationService.class);

    private static final BigDecimal MAX_FRONT_BACK_DTI = new BigDecimal("0.4300");
    private static final BigDecimal MAX_STANDARD_LTV = new BigDecimal("0.8000");

    private final UnderwritingDecisionRepository repository;
    private final ExecutorService executor;

    public UnderwritingEvaluationService(
            UnderwritingDecisionRepository repository,
            ExecutorService underwritingExecutor
    ) {
        this.repository = repository;
        this.executor = underwritingExecutor;
    }

    @Transactional
    public UnderwritingDecisionEntity evaluateAndPersist(LoanApplicationSubmittedEvent event) {
        if (repository.existsById(event.applicationId())) {
            log.info("Application {} already evaluated (idempotent skip)", event.applicationId());
            return repository.findById(event.applicationId()).orElseThrow();
        }

        // Run independent underwriting checks concurrently via CompletableFuture
        CompletableFuture<RuleCheckResult> dtiFuture =
                CompletableFuture.supplyAsync(() -> evaluateDtiRule(event), executor);

        CompletableFuture<RuleCheckResult> ltvFuture =
                CompletableFuture.supplyAsync(() -> evaluateLtvRule(event), executor);

        CompletableFuture<RuleCheckResult> creditFuture =
                CompletableFuture.supplyAsync(() -> evaluateCreditAndDocsRule(event), executor);

        CompletableFuture.allOf(dtiFuture, ltvFuture, creditFuture).join();

        RuleCheckResult dtiResult = dtiFuture.join();
        RuleCheckResult ltvResult = ltvFuture.join();
        RuleCheckResult creditResult = creditFuture.join();

        List<RuleCheckResult> allChecks = List.of(dtiResult, ltvResult, creditResult);

        long passedCount = allChecks.stream().filter(RuleCheckResult::passed).count();
        String decisionStatus = switch ((int) passedCount) {
            case 3 -> "APPROVED";
            case 2 -> "MANUAL_REVIEW";
            default -> "DECLINED";
        };

        int creditScore = creditResult.metricValue().intValue();
        String riskTier = determineRiskTier(dtiResult.metricValue(), ltvResult.metricValue(), creditScore);

        String reasons = allChecks.stream()
                .map(r -> r.ruleName() + ": " + (r.passed() ? "PASS" : "FAIL") + " (" + r.note() + ")")
                .collect(Collectors.joining(" | "));

        UnderwritingDecisionEntity entity = new UnderwritingDecisionEntity();
        entity.setApplicationId(event.applicationId());
        entity.setSubmittedBy(event.submittedBy());
        entity.setBorrowerName(event.borrowerName());
        entity.setBorrowerEmail(event.borrowerEmail());
        entity.setLoanAmount(event.loanAmount());
        entity.setPropertyValue(event.propertyValue());
        entity.setAnnualIncome(event.annualIncome());
        entity.setMonthlyDebt(event.monthlyDebt());
        entity.setDtiRatio(dtiResult.metricValue());
        entity.setLtvRatio(ltvResult.metricValue());
        entity.setCreditRiskScore(creditScore);
        entity.setRiskTier(riskTier);
        entity.setDecisionStatus(decisionStatus);
        entity.setDecisionReasons(reasons);
        entity.setDocumentCount(event.documentKeys() != null ? event.documentKeys().size() : 0);
        entity.setSubmittedAt(event.submittedAt());
        entity.setEvaluatedAt(Instant.now());

        return repository.save(entity);
    }

    private RuleCheckResult evaluateDtiRule(LoanApplicationSubmittedEvent event) {
        // Estimate monthly principal+interest at ~0.65% of loan amount + existing monthly debt
        BigDecimal estimatedMonthlyMortgage = event.loanAmount().multiply(new BigDecimal("0.0065"));
        BigDecimal totalMonthlyObligations = event.monthlyDebt().add(estimatedMonthlyMortgage);
        BigDecimal grossMonthlyIncome = event.annualIncome().divide(BigDecimal.valueOf(12), 4, RoundingMode.HALF_UP);

        BigDecimal dti = totalMonthlyObligations.divide(grossMonthlyIncome, 4, RoundingMode.HALF_UP);
        boolean passed = dti.compareTo(MAX_FRONT_BACK_DTI) <= 0;
        return new RuleCheckResult("DTI_CHECK", passed, dti, "DTI=" + dti.movePointRight(2) + "% (max 43.00%)");
    }

    private RuleCheckResult evaluateLtvRule(LoanApplicationSubmittedEvent event) {
        BigDecimal ltv = event.loanAmount().divide(event.propertyValue(), 4, RoundingMode.HALF_UP);
        boolean passed = ltv.compareTo(MAX_STANDARD_LTV) <= 0;
        return new RuleCheckResult("LTV_CHECK", passed, ltv, "LTV=" + ltv.movePointRight(2) + "% (max 80.00%)");
    }

    private RuleCheckResult evaluateCreditAndDocsRule(LoanApplicationSubmittedEvent event) {
        int docCount = event.documentKeys() != null ? event.documentKeys().size() : 0;
        // Deterministic simulated bureau score (620..790) boosted by verified supporting docs
        int baseScore = 640 + Math.abs(event.borrowerEmail().hashCode() % 130);
        int adjustedScore = Math.min(850, baseScore + (docCount * 15));
        boolean passed = adjustedScore >= 680 && docCount >= 1;
        return new RuleCheckResult(
                "CREDIT_AND_DOCS_CHECK",
                passed,
                BigDecimal.valueOf(adjustedScore),
                "Score=" + adjustedScore + ", Docs=" + docCount
        );
    }

    private String determineRiskTier(BigDecimal dti, BigDecimal ltv, int creditScore) {
        if (creditScore >= 740 && dti.compareTo(new BigDecimal("0.3600")) <= 0 && ltv.compareTo(new BigDecimal("0.7500")) <= 0) {
            return "PRIME";
        }
        if (creditScore >= 680 && dti.compareTo(MAX_FRONT_BACK_DTI) <= 0) {
            return "NEAR_PRIME";
        }
        return "HIGH_RISK";
    }

    @Transactional(readOnly = true)
    public PortfolioAnalyticsSummary buildPortfolioSummary() {
        List<UnderwritingDecisionEntity> all = repository.findAll();

        BigDecimal totalApprovedVolume = all.stream()
                .filter(d -> "APPROVED".equals(d.getDecisionStatus()))
                .map(UnderwritingDecisionEntity::getLoanAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        double avgDtiPercent = all.stream()
                .mapToDouble(d -> d.getDtiRatio().doubleValue() * 100.0)
                .average()
                .orElse(0.0);

        Map<String, Long> countByStatus = all.stream()
                .collect(Collectors.groupingBy(
                        UnderwritingDecisionEntity::getDecisionStatus,
                        Collectors.counting()
                ));

        Map<String, List<String>> idsByTier = all.stream()
                .collect(Collectors.groupingBy(
                        UnderwritingDecisionEntity::getRiskTier,
                        Collectors.mapping(UnderwritingDecisionEntity::getApplicationId, Collectors.toList())
                ));

        return new PortfolioAnalyticsSummary(
                all.size(),
                totalApprovedVolume,
                Math.round(avgDtiPercent * 100.0) / 100.0,
                countByStatus,
                idsByTier
        );
    }

    @Transactional(readOnly = true)
    public List<RankedLoanProjection> getWindowRankedLoans() {
        try (Stream<UnderwritingDecisionRepository.RankedLoanRow> rows =
                     repository.findAllWithWindowAnalytics().stream()) {
            return rows.map(r -> new RankedLoanProjection(
                    r.getApplicationId(),
                    r.getBorrowerName(),
                    r.getRiskTier(),
                    r.getDecisionStatus(),
                    r.getLoanAmount(),
                    r.getDtiRatio(),
                    r.getLtvRatio(),
                    r.getTierLoanRank(),
                    r.getTierAvgLoanAmount(),
                    r.getPreviousBorrowerLoanAmount()
            )).toList();
        }
    }
}