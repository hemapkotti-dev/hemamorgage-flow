package com.hemamorgage.underwriting.kafka;

import com.hemamorgage.underwriting.entity.UnderwritingDecisionEntity;
import com.hemamorgage.underwriting.model.UnderwritingModels.LoanApplicationSubmittedEvent;
import com.hemamorgage.underwriting.service.UnderwritingEvaluationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class LoanSubmittedConsumer {

    private static final Logger log = LoggerFactory.getLogger(LoanSubmittedConsumer.class);

    private final UnderwritingEvaluationService evaluationService;

    public LoanSubmittedConsumer(UnderwritingEvaluationService evaluationService) {
        this.evaluationService = evaluationService;
    }

    @KafkaListener(
            topics = "${app.kafka.topic-loan-submitted}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void onLoanSubmitted(LoanApplicationSubmittedEvent event) {
        log.info("Received LoanApplicationSubmittedEvent for applicationId={}", event.applicationId());
        UnderwritingDecisionEntity decision = evaluationService.evaluateAndPersist(event);
        log.info("Completed underwriting for {} -> status={}, tier={}, DTI={}, LTV={}",
                decision.getApplicationId(),
                decision.getDecisionStatus(),
                decision.getRiskTier(),
                decision.getDtiRatio(),
                decision.getLtvRatio());
    }
}