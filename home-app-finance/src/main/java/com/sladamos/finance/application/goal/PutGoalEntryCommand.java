package com.sladamos.finance.application.goal;

import com.sladamos.finance.domain.goal.GoalEntry;
import com.sladamos.finance.domain.goal.GoalId;

public record PutGoalEntryCommand(GoalId goalId, GoalEntry entry) {}
