export interface LoginRequest {
  username: string;
  password: string;
}

export interface AuthTokenResponse {
  accessToken: string;
  tokenType: string;
  expiresInSeconds: number;
}

export interface LoanApplicationPayload {
  borrowerName: string;
  borrowerEmail: string;
  loanAmount: number;
  propertyValue: number;
  annualIncome: number;
  monthlyDebt: number;
}

export interface LoanSubmissionResponse {
  applicationId: string;
  status: string;
  uploadedDocumentKeys: string[];
  submittedAt: string;
}

export interface UnderwritingDecision {
  applicationId: string;
  submittedBy: string;
  borrowerName: string;
  borrowerEmail: string;
  loanAmount: number;
  propertyValue: number;
  annualIncome: number;
  monthlyDebt: number;
  dtiRatio: number;
  ltvRatio: number;
  creditRiskScore: number;
  riskTier: string;
  decisionStatus: string;
  decisionReasons: string;
  documentCount: number;
  submittedAt: string;
  evaluatedAt: string;
}

export interface PortfolioAnalyticsSummary {
  totalApplications: number;
  totalApprovedVolume: number;
  averageDtiPercent: number;
  countByDecisionStatus: Record<string, number>;
  applicationIdsByRiskTier: Record<string, string[]>;
}

export interface RankedLoanProjection {
  applicationId: string;
  borrowerName: string;
  riskTier: string;
  decisionStatus: string;
  loanAmount: number;
  dtiRatio: number;
  ltvRatio: number;
  tierLoanRank: number;
  tierAvgLoanAmount: number;
  previousBorrowerLoanAmount: number | null;
}