import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { LoanWorkflowService } from '../../services/loan-workflow.service';
import { AuthService } from '../../services/auth.service';
import {
  LoanSubmissionResponse,
  PortfolioAnalyticsSummary,
  RankedLoanProjection,
  UnderwritingDecision
} from '../../models/loan.models';

@Component({
  selector: 'app-loan-workspace',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  template: `
    <div class="workspace">
      <header class="topbar">
        <div>
          <h1>HemaMorgageFlow Underwriting Workbench</h1>
          <p>Submit applications to ingestion (:8081) and inspect underwriting decisions (:8082)</p>
        </div>
        <div class="actions">
          <button type="button" class="secondary" (click)="refreshUnderwritingData()">Refresh Queue</button>
          <button type="button" class="danger" (click)="logout()">Logout</button>
        </div>
      </header>

      <section class="panel">
        <h2>New Mortgage Application (Reactive Form)</h2>
        <form [formGroup]="loanForm" (ngSubmit)="onSubmitLoan()" class="loan-grid">
          <label>
            Borrower Name
            <input type="text" formControlName="borrowerName" placeholder="Priya Nair" />
            @if (loanForm.controls.borrowerName.touched && loanForm.controls.borrowerName.invalid) {
              <small class="field-error">Borrower name is required.</small>
            }
          </label>

          <label>
            Borrower Email
            <input type="email" formControlName="borrowerEmail" placeholder="priya.nair@example.com" />
            @if (loanForm.controls.borrowerEmail.touched && loanForm.controls.borrowerEmail.invalid) {
              <small class="field-error">Enter a valid email address.</small>
            }
          </label>

          <label>
            Loan Amount ($)
            <input type="number" formControlName="loanAmount" min="10000" step="1000" />
            @if (loanForm.controls.loanAmount.touched && loanForm.controls.loanAmount.invalid) {
              <small class="field-error">Minimum loan amount is $10,000.</small>
            }
          </label>

          <label>
            Property Value ($)
            <input type="number" formControlName="propertyValue" min="10000" step="1000" />
            @if (loanForm.controls.propertyValue.touched && loanForm.controls.propertyValue.invalid) {
              <small class="field-error">Minimum property value is $10,000.</small>
            }
          </label>

          <label>
            Annual Income ($)
            <input type="number" formControlName="annualIncome" min="1000" step="1000" />
            @if (loanForm.controls.annualIncome.touched && loanForm.controls.annualIncome.invalid) {
              <small class="field-error">Annual income must be at least $1,000.</small>
            }
          </label>

          <label>
            Existing Monthly Debt ($)
            <input type="number" formControlName="monthlyDebt" min="0" step="50" />
            @if (loanForm.controls.monthlyDebt.touched && loanForm.controls.monthlyDebt.invalid) {
              <small class="field-error">Monthly debt cannot be negative.</small>
            }
          </label>

          <label class="full-span">
            Supporting Documents (Paystubs, W-2, Appraisal - uploaded to MinIO)
            <input type="file" multiple (change)="onFilesSelected($event)" />
            @if (selectedFiles().length > 0) {
              <small class="file-list">
                Selected ({{ selectedFiles().length }}): {{ fileNamesText() }}
              </small>
            }
          </label>

          <div class="full-span submit-row">
            <button type="submit" [disabled]="loanForm.invalid || submitting()">
              {{ submitting() ? 'Submitting & Uploading...' : 'Submit Loan Application' }}
            </button>
          </div>
        </form>

        @if (submissionResult(); as res) {
          <div class="success-box">
            <strong>Queued {{ res.applicationId }}</strong> — Status: <code>{{ res.status }}</code>
            <div>Uploaded MinIO keys: {{ res.uploadedDocumentKeys.length }}</div>
          </div>
        }

        @if (submitError()) {
          <div class="error-box">{{ submitError() }}</div>
        }
      </section>

      @if (summary(); as s) {
        <section class="metrics-row">
          <div class="metric-card">
            <span>Total Evaluated</span>
            <strong>{{ s.totalApplications }}</strong>
          </div>
          <div class="metric-card">
            <span>Approved Volume</span>
            <strong>{{ s.totalApprovedVolume | currency:'USD':'symbol':'1.0-0' }}</strong>
          </div>
          <div class="metric-card">
            <span>Average DTI</span>
            <strong>{{ s.averageDtiPercent }}%</strong>
          </div>
        </section>
      }

      <section class="panel">
        <h2>Underwriting Decisions</h2>
        <table>
          <thead>
            <tr>
              <th>App ID</th>
              <th>Borrower</th>
              <th>Loan</th>
              <th>DTI</th>
              <th>LTV</th>
              <th>Tier</th>
              <th>Decision</th>
            </tr>
          </thead>
          <tbody>
            @for (d of decisions(); track d.applicationId) {
              <tr>
                <td><code>{{ d.applicationId }}</code></td>
                <td>{{ d.borrowerName }}</td>
                <td>{{ d.loanAmount | currency:'USD':'symbol':'1.0-0' }}</td>
                <td>{{ (d.dtiRatio * 100) | number:'1.1-1' }}%</td>
                <td>{{ (d.ltvRatio * 100) | number:'1.1-1' }}%</td>
                <td>{{ d.riskTier }}</td>
                <td><strong>{{ d.decisionStatus }}</strong></td>
              </tr>
            } @empty {
              <tr><td colspan="7">No underwriting decisions recorded yet.</td></tr>
            }
          </tbody>
        </table>
      </section>

      <section class="panel">
        <h2>Window Function Analytics (RANK, Tier AVG, Borrower LAG)</h2>
        <table>
          <thead>
            <tr>
              <th>App ID</th>
              <th>Risk Tier</th>
              <th>Rank in Tier</th>
              <th>Tier Avg Loan</th>
              <th>Prev Borrower Loan</th>
            </tr>
          </thead>
          <tbody>
            @for (row of rankedLoans(); track row.applicationId) {
              <tr>
                <td><code>{{ row.applicationId }}</code></td>
                <td>{{ row.riskTier }}</td>
                <td>#{{ row.tierLoanRank }}</td>
                <td>{{ row.tierAvgLoanAmount | currency:'USD':'symbol':'1.0-0' }}</td>
                <td>
                  {{ row.previousBorrowerLoanAmount !== null
                    ? (row.previousBorrowerLoanAmount | currency:'USD':'symbol':'1.0-0')
                    : '—' }}
                </td>
              </tr>
            } @empty {
              <tr><td colspan="5">No ranked loan rows available yet.</td></tr>
            }
          </tbody>
        </table>
      </section>
    </div>
  `,
  styles: [`
    .workspace { max-width: 1120px; margin: 1.5rem auto; padding: 0 1rem; display: flex; flex-direction: column; gap: 1.25rem; }
    .topbar { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 1rem; }
    .topbar h1 { margin: 0; font-size: 1.45rem; }
    .topbar p { margin: 0.25rem 0 0; color: #57606a; font-size: 0.9rem; }
    .actions { display: flex; gap: 0.5rem; }
    .panel { border: 1px solid #d0d7de; border-radius: 8px; padding: 1.25rem; background: #fff; }
    .panel h2 { margin-top: 0; font-size: 1.15rem; }
    .loan-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(240px, 1fr)); gap: 1rem; }
    label { display: flex; flex-direction: column; gap: 0.35rem; font-weight: 600; font-size: 0.875rem; }
    input { padding: 0.5rem 0.65rem; border: 1px solid #8c959f; border-radius: 6px; font-size: 0.95rem; }
    .full-span { grid-column: 1 / -1; }
    .submit-row { display: flex; justify-content: flex-end; }
    button { padding: 0.6rem 1rem; background: #0969da; color: #fff; border: 0; border-radius: 6px; font-weight: 600; cursor: pointer; }
    button.secondary { background: #6e7781; }
    button.danger { background: #cf222e; }
    button:disabled { opacity: 0.6; cursor: not-allowed; }
    .field-error { color: #cf222e; font-weight: 500; }
    .file-list { color: #57606a; font-weight: 400; }
    .success-box { margin-top: 1rem; padding: 0.75rem; border-radius: 6px; background: #dafbe1; color: #116329; }
    .error-box { margin-top: 1rem; padding: 0.75rem; border-radius: 6px; background: #ffebe9; color: #cf222e; }
    .metrics-row { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 1rem; }
    .metric-card { border: 1px solid #d0d7de; border-radius: 8px; padding: 1rem; display: flex; flex-direction: column; gap: 0.35rem; }
    .metric-card span { color: #57606a; font-size: 0.85rem; }
    .metric-card strong { font-size: 1.35rem; }
    table { width: 100%; border-collapse: collapse; font-size: 0.9rem; }
    th, td { text-align: left; padding: 0.6rem; border-bottom: 1px solid #d8dee4; }
  `]
})
export class LoanWorkspaceComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly loanService = inject(LoanWorkflowService);
  private readonly authService = inject(AuthService);

  readonly selectedFiles = signal<File[]>([]);
  readonly submitting = signal(false);
  readonly submissionResult = signal<LoanSubmissionResponse | null>(null);
  readonly submitError = signal<string | null>(null);
  readonly decisions = signal<UnderwritingDecision[]>([]);
  readonly summary = signal<PortfolioAnalyticsSummary | null>(null);
  readonly rankedLoans = signal<RankedLoanProjection[]>([]);

  readonly loanForm = this.fb.nonNullable.group({
    borrowerName: ['Priya Nair', [Validators.required, Validators.minLength(2)]],
    borrowerEmail: ['priya.nair@example.com', [Validators.required, Validators.email]],
    loanAmount: [320000, [Validators.required, Validators.min(10000)]],
    propertyValue: [450000, [Validators.required, Validators.min(10000)]],
    annualIncome: [145000, [Validators.required, Validators.min(1000)]],
    monthlyDebt: [650, [Validators.required, Validators.min(0)]]
  });

  ngOnInit(): void {
    this.refreshUnderwritingData();
  }

  onFilesSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const files = input.files ? Array.from(input.files) : [];
    this.selectedFiles.set(files);
  }

  fileNamesText(): string {
    return this.selectedFiles()
      .map((f) => f.name)
      .join(', ');
  }

  onSubmitLoan(): void {
    if (this.loanForm.invalid || this.submitting()) {
      this.loanForm.markAllAsTouched();
      return;
    }

    this.submitting.set(true);
    this.submitError.set(null);
    this.submissionResult.set(null);

    const raw = this.loanForm.getRawValue();
    this.loanService
      .submitLoanApplication(
        {
          borrowerName: raw.borrowerName.trim(),
          borrowerEmail: raw.borrowerEmail.trim(),
          loanAmount: Number(raw.loanAmount),
          propertyValue: Number(raw.propertyValue),
          annualIncome: Number(raw.annualIncome),
          monthlyDebt: Number(raw.monthlyDebt)
        },
        this.selectedFiles()
      )
      .subscribe({
        next: (res) => {
          this.submitting.set(false);
          this.submissionResult.set(res);
          this.selectedFiles.set([]);
          setTimeout(() => this.refreshUnderwritingData(), 800);
        },
        error: (err) => {
          this.submitting.set(false);
          this.submitError.set(
            err?.error?.message || 'Failed to submit loan application to loan-ingestion-service.'
          );
        }
      });
  }

  refreshUnderwritingData(): void {
    this.loanService.getDecisions().subscribe({
      next: (rows) => this.decisions.set(rows),
      error: () => {}
    });
    this.loanService.getPortfolioSummary().subscribe({
      next: (data) => this.summary.set(data),
      error: () => {}
    });
    this.loanService.getRankedLoans().subscribe({
      next: (rows) => this.rankedLoans.set(rows),
      error: () => {}
    });
  }

  logout(): void {
    this.authService.logout();
  }
}