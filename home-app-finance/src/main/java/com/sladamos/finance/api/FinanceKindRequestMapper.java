package com.sladamos.finance.api;

import com.sladamos.finance.api.request.PatchExpenseKindRequest;
import com.sladamos.finance.api.request.PutExpenseKindRequest;
import com.sladamos.finance.api.request.PutHighlightedKindsRequest;
import com.sladamos.finance.application.kind.HighlightKindsCommand;
import com.sladamos.finance.application.kind.PatchExpenseKindCommand;
import com.sladamos.finance.application.kind.PutExpenseKindCommand;
import com.sladamos.finance.domain.FinanceIcon;
import com.sladamos.finance.domain.FinanceName;
import com.sladamos.finance.domain.kind.ExpenseKindDetails;
import com.sladamos.finance.domain.kind.ExpenseKindId;
import com.sladamos.finance.domain.kind.HighlightedKinds;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class FinanceKindRequestMapper {

    public PutExpenseKindCommand putExpenseKindCommand(ExpenseKindId id, PutExpenseKindRequest request) {
        FinanceName name = new FinanceName(request.name());
        FinanceIcon icon = new FinanceIcon(request.icon());
        ExpenseKindDetails details = new ExpenseKindDetails(name, icon, request.purpose());
        return new PutExpenseKindCommand(id, details);
    }

    public PatchExpenseKindCommand patchExpenseKindCommand(ExpenseKindId id, PatchExpenseKindRequest request) {
        FinanceName name = request.name() == null ? null : new FinanceName(request.name());
        FinanceIcon icon = request.icon() == null ? null : new FinanceIcon(request.icon());
        return new PatchExpenseKindCommand(id, name, icon, request.purpose(), request.archived());
    }

    public HighlightKindsCommand highlightKindsCommand(PutHighlightedKindsRequest request) {
        List<UUID> ids = request.kindIds() == null ? List.of() : request.kindIds();
        Set<ExpenseKindId> kindIds = ids.stream().map(ExpenseKindId::new).collect(Collectors.toSet());
        HighlightedKinds highlightedKinds = new HighlightedKinds(request.mode(), kindIds);
        return new HighlightKindsCommand(highlightedKinds);
    }
}
