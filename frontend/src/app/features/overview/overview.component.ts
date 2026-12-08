import { Component, effect, EventEmitter, inject, Output, signal } from '@angular/core';
import { OverviewService } from '../../core/services/overview.service';
import { OverviewStats } from '../../core/models/overview.model';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-overview',
  standalone: true,
  templateUrl: './overview.component.html',
  styleUrl: './overview.component.scss'
})
export class OverviewComponent {
  private readonly overviewService = inject(OverviewService);
  private readonly authService = inject(AuthService);

  @Output() navigate = new EventEmitter<string>();

  stats = signal<OverviewStats | null>(null);
  loading = signal(true);

  constructor() {
    effect((onCleanup) => {
      if (!this.authService.token()) {
        this.stats.set(null);
        this.loading.set(false);
        return;
      }

      this.loading.set(true);
      const subscription = this.overviewService.getStats().subscribe({
        next: (data) => {
          this.stats.set(data);
          this.loading.set(false);
        },
        error: (err) => {
          console.error('Failed to load overview stats', err);
          this.loading.set(false);
        }
      });

      onCleanup(() => subscription.unsubscribe());
    });
  }

  formatCount(val: number | undefined): string {
    if (val === undefined || val === null) return '00';
    return val < 10 ? `0${val}` : `${val}`;
  }
}