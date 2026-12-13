package com.sladamos.finance.application.goal;

import com.sladamos.finance.domain.goal.GoalDetails;
import com.sladamos.finance.domain.goal.GoalId;

public record PutGoalCommand(GoalId id, GoalDetails details) {}
