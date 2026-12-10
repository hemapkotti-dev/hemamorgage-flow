package com.hemamorgage.ingestion.model;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class LoanModels {

    private LoanModels() {}

    public record LoginRequest(
            @NotBlank String username,
            @NotBlank String password
    ) {}

    public record AuthTokenResponse(
            String accessToken,
            String tokenType,
            long expiresInSeconds
    ) {}

    public record LoanApplicationRequest(
            @NotBlank String borrowerName,
            @Email @NotBlank String borrowerEmail,
            @NotNull @DecimalMin("10000.00") BigDecimal loanAmount,
            @NotNull @DecimalMin("10000.00") BigDecimal propertyValue,
            @NotNull @DecimalMin("1000.00") BigDecimal annualIncome,
            @NotNull @DecimalMin("0.00") BigDecimal monthlyDebt
    ) {}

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

    public record LoanSubmissionResponse(
            String applicationId,
            String status,
            List<String> uploadedDocumentKeys,
            Instant submittedAt
    ) {}
}