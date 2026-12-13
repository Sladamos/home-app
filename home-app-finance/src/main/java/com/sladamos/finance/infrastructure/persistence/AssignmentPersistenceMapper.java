package com.sladamos.finance.infrastructure.persistence;

import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.assignment.Assignment;
import com.sladamos.finance.domain.assignment.AssignmentId;
import com.sladamos.finance.domain.assignment.PurposeShare;
import org.springframework.stereotype.Component;

@Component
public class AssignmentPersistenceMapper {

    public Assignment toAssignment(AssignmentJpaEntity entity) {
        AssignmentId id = new AssignmentId(entity.getId());
        AccountId accountId = new AccountId(entity.getAccountId());
        MoneyAmount amount = new MoneyAmount(entity.getAmount());
        PurposeShare share = new PurposeShare(entity.getPurpose(), amount);
        return new Assignment(id, accountId, share, entity.getDate());
    }

    public void copy(Assignment assignment, AssignmentJpaEntity entity) {
        PurposeShare share = assignment.share();
        entity.setAccountId(assignment.accountId().value());
        entity.setPurpose(share.purpose());
        entity.setAmount(share.amount().cents());
        entity.setDate(assignment.date());
    }
}
