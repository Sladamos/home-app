import { Injectable, computed, inject, signal } from '@angular/core';
import { LocalFormatService, ToastService } from '@home-app/shell';
import { Observable, finalize, tap } from 'rxjs';
import { ChessRecord, ChessTimeClass } from '../data/sport-models';
import { SportApiService } from '../data/sport-api.service';
import { messageKeyOf } from '../shared/problem-message';
import { ChessColourChoice, ChessStatsService } from './chess-stats.service';

export type ChessReading = 'IDLE' | 'READING' | 'FAILED';

@Injectable({ providedIn: 'root' })
export class ChessService {
  private readonly sportApiService = inject(SportApiService);
  private readonly chessStatsService = inject(ChessStatsService);
  private readonly toastService = inject(ToastService);
  private readonly localFormatService = inject(LocalFormatService);
  private readonly savedLogin = signal<string | null>(null);
  private readonly readRecord = signal<ChessRecord | null>(null);
  private readonly readingState = signal<ChessReading>('IDLE');
  private readonly problemKey = signal<string | null>(null);
  private readonly chosenTimeClass = signal<ChessTimeClass | null>(null);

  readonly login = this.savedLogin.asReadonly();
  readonly record = this.readRecord.asReadonly();
  readonly reading = this.readingState.asReadonly();
  readonly problem = this.problemKey.asReadonly();
  readonly colour = signal<ChessColourChoice>('ALL');

  readonly timeClasses = computed(() => {
    const record = this.readRecord();
    return record ? this.chessStatsService.timeClassesOf(record) : [];
  });
  readonly timeClass = computed<ChessTimeClass>(() => {
    const offered = this.timeClasses();
    const chosen = this.chosenTimeClass();
    return chosen && offered.includes(chosen) ? chosen : (offered[0] ?? 'RAPID');
  });
  readonly games = computed(() => {
    const record = this.readRecord();
    return record ? this.chessStatsService.gamesOf(record, this.timeClass(), this.colour()) : [];
  });

  chooseTimeClass(timeClass: ChessTimeClass): void {
    this.chosenTimeClass.set(timeClass);
  }

  refreshLogin(): Observable<string | null> {
    return this.sportApiService.chessLogin().pipe(
      tap((login) => {
        this.savedLogin.set(login);
        this.readRecord.set(null);
        this.problemKey.set(null);
        this.readingState.set('IDLE');
      }),
    );
  }

  open(): void {
    if (this.savedLogin() && !this.readRecord() && this.readingState() === 'IDLE') {
      this.read();
    }
  }

  connect(login: string): void {
    const trimmed = login.trim();
    if (!trimmed) {
      this.toastService.show({ messageKey: 'sport.chess.typeLogin' });
      return;
    }
    if (this.readingState() === 'READING') {
      return;
    }
    this.readingState.set('READING');
    this.sportApiService.connectChess(trimmed).subscribe({
      next: () => {
        this.savedLogin.set(trimmed);
        this.readRecord.set(null);
        this.read();
      },
      error: (problem: unknown) => this.fail(problem),
    });
  }

  refresh(): void {
    if (this.readingState() !== 'READING' && this.savedLogin()) {
      this.read();
    }
  }

  forget(): void {
    this.sportApiService.forgetChess().subscribe({
      next: () => {
        this.savedLogin.set(null);
        this.readRecord.set(null);
        this.problemKey.set(null);
        this.readingState.set('IDLE');
      },
      error: (problem: unknown) => this.toastService.show({ messageKey: messageKeyOf(problem) }),
    });
  }

  private read(): void {
    this.readingState.set('READING');
    this.problemKey.set(null);
    this.sportApiService
      .chess()
      .pipe(
        finalize(() => this.readingState.update((state) => (state === 'READING' ? 'IDLE' : state))),
      )
      .subscribe({
        next: (record) => {
          this.readRecord.set(record);
          this.toastService.show({
            messageKey: this.localFormatService.pluralKey('sport.chess.read', record.games.length),
            params: { count: record.games.length },
          });
        },
        error: (problem: unknown) => this.fail(problem),
      });
  }

  private fail(problem: unknown): void {
    const messageKey = messageKeyOf(problem);
    this.problemKey.set(messageKey);
    this.readingState.set('FAILED');
    this.toastService.show({ messageKey });
  }
}
