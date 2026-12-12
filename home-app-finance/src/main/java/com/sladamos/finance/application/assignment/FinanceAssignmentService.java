package com.sladamos.finance.application.assignment;

import com.sladamos.finance.application.PutOutcome;
import com.sladamos.finance.domain.account.Account;
import com.sladamos.finance.domain.account.AccountRepository;
import com.sladamos.finance.domain.assignment.Assignment;
import com.sladamos.finance.domain.assignment.AssignmentId;
import com.sladamos.finance.domain.assignment.AssignmentRepository;
import com.sladamos.finance.domain.assignment.PurposeShare;
import com.sladamos.finance.domain.exception.FinanceRuleViolationException;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class FinanceAssignmentService {

    private final AssignmentRepository assignmentRepository;
    private final AccountRepository accountRepository;

    public FinanceAssignmentService(AssignmentRepository assignmentRepository, AccountRepository accountRepository) {
        this.assignmentRepository = assignmentRepository;
        this.accountRepository = accountRepository;
    }

    @Transactional(readOnly = true)
    public List<AssignmentView> newestFirst() {
        return assignmentRepository.newestFirst().stream().map(this::viewOf).toList();
    }

    public PutOutcome put(PutAssignmentCommand command) {
        Assignment assignment = command.assignment();
        Account account = accountRepository
                .findById(assignment.accountId())
                .orElseThrow(() -> new FinanceRuleViolationException("finance.operation.unknownAccount"));
        if (!account.isEveryday()) {
            throw new FinanceRuleViolationException("finance.assignment.account");
        }
        Optional<Assignment> existing = assignmentRepository.findById(assignment.id());
        assignmentRepository.save(assignment);
        return existing.isPresent() ? PutOutcome.ALREADY_EXISTED : PutOutcome.CREATED;
    }

    public void remove(AssignmentId id) {
        assignmentRepository.remove(id);
    }

    private AssignmentView viewOf(Assignment assignment) {
        PurposeShare share = assignment.share();
        return new AssignmentView(
                assignment.id().value(),
                assignment.accountId().value(),
                share.purpose(),
                share.amount().cents(),
                assignment.date());
    }
}
