package com.hemamorgage.ingestion.controller;

import com.hemamorgage.ingestion.kafka.LoanEventProducer;
import com.hemamorgage.ingestion.model.LoanModels.LoanApplicationRequest;
import com.hemamorgage.ingestion.model.LoanModels.LoanApplicationSubmittedEvent;
import com.hemamorgage.ingestion.model.LoanModels.LoanSubmissionResponse;
import com.hemamorgage.ingestion.service.S3StorageService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/loans")
public class LoanIngestionController {

    private final S3StorageService s3StorageService;
    private final LoanEventProducer loanEventProducer;

    public LoanIngestionController(S3StorageService s3StorageService, LoanEventProducer loanEventProducer) {
        this.s3StorageService = s3StorageService;
        this.loanEventProducer = loanEventProducer;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<LoanSubmissionResponse> submitLoan(
            @Valid @RequestPart("application") LoanApplicationRequest application,
            @RequestPart(value = "documents", required = false) List<MultipartFile> documents,
            Principal principal
    ) {
        String applicationId = "LN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Instant submittedAt = Instant.now();
        String submittedBy = principal != null ? principal.getName() : "anonymous";

        List<String> uploadedKeys = s3StorageService.uploadLoanDocuments(applicationId, documents);

        LoanApplicationSubmittedEvent event = new LoanApplicationSubmittedEvent(
                applicationId,
                submittedBy,
                application.borrowerName(),
                application.borrowerEmail(),
                application.loanAmount(),
                application.propertyValue(),
                application.annualIncome(),
                application.monthlyDebt(),
                uploadedKeys,
                submittedAt
        );

        loanEventProducer.publishLoanSubmitted(event);

        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(new LoanSubmissionResponse(applicationId, "INGESTED_AND_QUEUED", uploadedKeys, submittedAt));
    }
}