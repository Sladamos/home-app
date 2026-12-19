import { Injectable } from '@angular/core';
import { Interval, TaskDue } from '../data/organizer-models';

const MILLIS_IN_DAY = 86_400_000;
const DAYS_IN_WEEK = 7;
const MONTHS_IN_YEAR = 12;

@Injectable({ providedIn: 'root' })
export class CalendarDayService {
  plusDays(day: string, days: number): string {
    const date = this.dateOf(day);
    date.setUTCDate(date.getUTCDate() + days);
    return this.textOf(date);
  }

  plus(day: string, { count, unit }: Interval): string {
    switch (unit) {
      case 'DAY':
        return this.plusDays(day, count);
      case 'WEEK':
        return this.plusDays(day, count * DAYS_IN_WEEK);
      case 'MONTH':
        return this.plusMonths(day, count);
      case 'YEAR':
        return this.plusMonths(day, count * MONTHS_IN_YEAR);
    }
  }

  minutesBefore({ date, time }: TaskDue, minutes: number): TaskDue {
    const moment = new Date(`${date}T${time}:00Z`);
    moment.setUTCMinutes(moment.getUTCMinutes() - minutes);
    const [day, hour] = moment.toISOString().split('T');
    return { date: day, time: hour.slice(0, time.length) };
  }

  daysBetween(from: string, to: string): number {
    return Math.round((this.dateOf(to).getTime() - this.dateOf(from).getTime()) / MILLIS_IN_DAY);
  }

  wholeMonthsBetween(from: string, to: string): number {
    const [firstYear, firstMonth] = from.split('-').map(Number);
    const [lastYear, lastMonth] = to.split('-').map(Number);
    const months = (lastYear - firstYear) * MONTHS_IN_YEAR + lastMonth - firstMonth;
    return this.plusMonths(from, months) > to ? months - 1 : months;
  }

  daysSinceMonday(day: string): number {
    return (this.dateOf(day).getUTCDay() + DAYS_IN_WEEK - 1) % DAYS_IN_WEEK;
  }

  sundayOf(day: string): string {
    return this.plusDays(day, DAYS_IN_WEEK - 1 - this.daysSinceMonday(day));
  }

  existing(year: number, month: number, day: number): string | undefined {
    const date = new Date(Date.UTC(year, month - 1, day));
    const exists = date.getUTCMonth() === month - 1 && date.getUTCDate() === day;
    return exists ? this.textOf(date) : undefined;
  }

  shiftMonth(month: string, months: number): string {
    return this.plusMonths(`${month}-01`, months).slice(0, 7);
  }

  daysShownWith(month: string): readonly string[] {
    const first = `${month}-01`;
    const start = this.plusDays(first, -this.daysSinceMonday(first));
    const next = `${this.shiftMonth(month, 1)}-01`;
    const weeks = Math.ceil(this.daysBetween(start, next) / DAYS_IN_WEEK);
    return Array.from({ length: weeks * DAYS_IN_WEEK }, (_, index) => this.plusDays(start, index));
  }

  private plusMonths(day: string, months: number): string {
    const [year, month, dayOfMonth] = day.split('-').map(Number);
    const moved = new Date(Date.UTC(year, month - 1 + months, 1));
    const lastDay = new Date(Date.UTC(moved.getUTCFullYear(), moved.getUTCMonth() + 1, 0));
    moved.setUTCDate(Math.min(dayOfMonth, lastDay.getUTCDate()));
    return this.textOf(moved);
  }

  private dateOf(day: string): Date {
    return new Date(`${day}T00:00:00Z`);
  }

  private textOf(date: Date): string {
    return date.toISOString().slice(0, 10);
  }
}
