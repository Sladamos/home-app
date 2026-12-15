package com.sladamos.finance.application.recurring;

import com.sladamos.finance.domain.account.Account;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.account.AccountRepository;
import com.sladamos.finance.domain.exception.FinanceRuleViolationException;
import com.sladamos.finance.domain.recurring.MonthlyRhythm;
import com.sladamos.finance.domain.recurring.MonthlySchedule;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class FinanceRecurringScheduleService {

    private static final int OLDEST_START_IN_MONTHS = 12;

    private final AccountRepository accountRepository;
    private final Clock clock;

    public FinanceRecurringScheduleService(
            AccountRepository accountRepository, @Qualifier("financeClock") Clock clock) {
        this.accountRepository = accountRepository;
        this.clock = clock;
    }

    public MonthlySchedule scheduleOf(PlannedRhythm plannedRhythm, Optional<MonthlySchedule> current) {
        MonthlyRhythm rhythm = plannedRhythm.rhythm();
        LocalDate startDate = rhythm.startDate();
        LocalDate resumedFrom = plannedRhythm.resumedFrom() == null ? startDate : plannedRhythm.resumedFrom();
        YearMonth nextMonth = current.filter(
                        schedule -> schedule.rhythm().startDate().equals(startDate))
                .map(MonthlySchedule::nextMonth)
                .orElseGet(() -> YearMonth.from(resumedFrom));
        LocalDate nextDate = rhythm.firstDateSince(nextMonth);
        LocalDate oldest = LocalDate.now(clock).minusMonths(OLDEST_START_IN_MONTHS);
        if (nextDate.isBefore(oldest)) {
            throw new FinanceRuleViolationException("finance.recurring.tooEarly");
        }
        return new MonthlySchedule(rhythm, nextDate);
    }

    public boolean needsBooking(MonthlySchedule schedule, YearMonth month) {
        if (schedule.isBookedIn(month)) {
            return false;
        }
        LocalDate today = LocalDate.now(clock);
        if (!schedule.waitsIn(month, today)) {
            throw new FinanceRuleViolationException("finance.recurring.notDue");
        }
        return true;
    }

    public void ensureOpenAccount(AccountId accountId) {
        Account account = accountRepository
                .findById(accountId)
                .orElseThrow(() -> new FinanceRuleViolationException("finance.operation.unknownAccount"));
        if (account.archived()) {
            throw new FinanceRuleViolationException("finance.recurring.archivedAccount");
        }
    }
}
