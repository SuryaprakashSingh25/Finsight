import { HttpClient } from '@angular/common/http';
import { inject, Injectable, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { CompanySummary } from '../models/company.model';

@Injectable({
  providedIn: 'root'
})
export class CompanyService {
  private readonly http = inject(HttpClient);

  readonly companies = signal<CompanySummary[]>([]);

  getCompanies(): Observable<CompanySummary[]> {
    return this.http.get<CompanySummary[]>('/api/companies').pipe(
      tap((companies) => this.companies.set(companies))
    );
  }

  deleteCompany(company: string): Observable<void> {
    return this.http.delete<void>(`/api/companies/${encodeURIComponent(company)}`);
  }
}