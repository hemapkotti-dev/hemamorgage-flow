import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  LoanApplicationPayload,
  LoanSubmissionResponse,
  PortfolioAnalyticsSummary,
  RankedLoanProjection,
  UnderwritingDecision
} from '../models/loan.models';

@Injectable({ providedIn: 'root' })
export class LoanWorkflowService {
  private readonly http = inject(HttpClient);

  submitLoanApplication(
    payload: LoanApplicationPayload,
    files: File[]
  ): Observable<LoanSubmissionResponse> {
    const formData = new FormData();
    formData.append(
      'application',
      new Blob([JSON.stringify(payload)], { type: 'application/json' })
    );

    for (const file of files) {
      formData.append('documents', file, file.name);
    }

    return this.http.post<LoanSubmissionResponse>(
      `${environment.ingestionApiUrl}/loans`,
      formData
    );
  }

  getDecisions(): Observable<UnderwritingDecision[]> {
    return this.http.get<UnderwritingDecision[]>(`${environment.underwritingApiUrl}/decisions`);
  }

  getPortfolioSummary(): Observable<PortfolioAnalyticsSummary> {
    return this.http.get<PortfolioAnalyticsSummary>(
      `${environment.underwritingApiUrl}/analytics/summary`
    );
  }

  getRankedLoans(): Observable<RankedLoanProjection[]> {
    return this.http.get<RankedLoanProjection[]>(
      `${environment.underwritingApiUrl}/analytics/ranked`
    );
  }
}