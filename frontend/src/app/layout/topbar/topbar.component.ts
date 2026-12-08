import {
  Component,
  effect,
  ElementRef,
  EventEmitter,
  HostListener,
  inject,
  Input,
  Output,
  ViewChild
} from '@angular/core';
import { CompanyService } from '../../core/services/company.service';
import { CompanySummary } from '../../core/models/company.model';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-topbar',
  standalone: true,
  templateUrl: './topbar.component.html',
  styleUrl: './topbar.component.scss'
})
export class TopbarComponent {
  private readonly companyService = inject(CompanyService);
  readonly authService = inject(AuthService);

  @Input() activePage = 'Overview';
  @Input() searchQuery = '';
  @Output() toggleSidebar = new EventEmitter<void>();
  @Output() searchQueryChange = new EventEmitter<string>();
  @Output() navigate = new EventEmitter<string>();

  @ViewChild('searchInput') searchInput!: ElementRef<HTMLInputElement>;

  constructor() {
    effect((onCleanup) => {
      if (!this.authService.token()) {
        return;
      }

      const subscription = this.companyService.getCompanies().subscribe({
        error: (err) => console.error('Failed to load companies for search', err)
      });
      onCleanup(() => subscription.unsubscribe());
    });
  }

  get filteredCompanies(): CompanySummary[] {
    const q = this.searchQuery.trim().toLowerCase();
    if (!q) return [];
    return this.companyService.companies().filter(
      (c) =>
        c.company.toLowerCase().includes(q) ||
        c.reports.some((r) => r.documentTitle.toLowerCase().includes(q))
    );
  }

  @HostListener('window:keydown', ['$event'])
  handleGlobalShortcut(event: KeyboardEvent): void {
    if (
      event.key === '/' &&
      document.activeElement?.tagName !== 'INPUT' &&
      document.activeElement?.tagName !== 'TEXTAREA'
    ) {
      event.preventDefault();
      this.searchInput?.nativeElement.focus();
    }

    if (event.key === 'Escape') {
      if (document.activeElement === this.searchInput?.nativeElement) {
        this.clearSearch();
        this.searchInput.nativeElement.blur();
      }
    }
  }

  onSearch(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.searchQueryChange.emit(input.value);
  }

  clearSearch(): void {
    this.searchQueryChange.emit('');
    if (this.searchInput) {
      this.searchInput.nativeElement.value = '';
    }
  }

  selectCompanyFromSearch(company: string): void {
    this.clearSearch();
    this.navigate.emit('Companies');
  }

  get userInitial(): string {
    const name = this.authService.currentUser()?.fullName;
    return name ? name.trim().charAt(0).toUpperCase() : 'S';
  }
}