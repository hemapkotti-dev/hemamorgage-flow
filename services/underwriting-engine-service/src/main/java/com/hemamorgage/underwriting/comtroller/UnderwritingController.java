package com.hemamorgage.underwriting.controller;

import com.hemamorgage.underwriting.entity.UnderwritingDecisionEntity;
import com.hemamorgage.underwriting.model.UnderwritingModels.PortfolioAnalyticsSummary;
import com.hemamorgage.underwriting.model.UnderwritingModels.RankedLoanProjection;
import com.hemamorgage.underwriting.repository.UnderwritingDecisionRepository;
import com.hemamorgage.underwriting.service.UnderwritingEvaluationService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/underwriting")
@CrossOrigin(origins = "http://localhost:4200")
public class UnderwritingController {

    private final UnderwritingDecisionRepository repository;
    private final UnderwritingEvaluationService evaluationService;

    public UnderwritingController(
            UnderwritingDecisionRepository repository,
            UnderwritingEvaluationService evaluationService
    ) {
        this.repository = repository;
        this.evaluationService = evaluationService;
    }

    @GetMapping("/decisions")
    public List<UnderwritingDecisionEntity> getAllDecisions() {
        return repository.findAll();
    }

    @GetMapping("/decisions/{applicationId}")
    public ResponseEntity<UnderwritingDecisionEntity> getDecisionById(@PathVariable String applicationId) {
        return repository.findById(applicationId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/analytics/summary")
    public PortfolioAnalyticsSummary getPortfolioSummary() {
        return evaluationService.buildPortfolioSummary();
    }

    @GetMapping("/analytics/ranked")
    public List<RankedLoanProjection> getWindowRankedLoans() {
        return evaluationService.getWindowRankedLoans();
    }
}