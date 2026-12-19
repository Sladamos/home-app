package com.sladamos.scanner.organizer

import java.time.LocalDate

class TaskOperations(private val today: () -> LocalDate, private val newId: () -> String) {

    fun finish(seenTask: SeenTask): TaskOperation = completion(seenTask, NextChoice.SCHEDULE, null)

    fun finishUntil(seenTask: SeenTask, nextDate: LocalDate): TaskOperation {
        return completion(seenTask, NextChoice.CHOSEN, nextDate)
    }

    fun finishWithoutDate(seenTask: SeenTask): TaskOperation = completion(seenTask, NextChoice.UNDATED, null)

    fun undoCompletion(completionId: String): TaskOperation {
        return TaskOperation("undo_phone_completion", mapOf("completion_id" to completionId))
    }

    fun undoOf(completion: TaskOperation): TaskOperation {
        return undoCompletion(completion.arguments["completion_id"].toString())
    }

    fun move(seenTask: SeenTask, newDate: LocalDate, wholeSchedule: Boolean): TaskOperation {
        val arguments = mapOf(
            "task_id" to seenTask.id,
            "seen_date" to seenTask.date?.toString(),
            "new_date" to newDate.toString(),
            "whole_schedule" to wholeSchedule,
        )
        return TaskOperation("move_phone_task", arguments)
    }

    fun moveToTomorrow(seenTask: SeenTask): TaskOperation {
        val tomorrow = today().plusDays(1)
        return move(seenTask, tomorrow, false)
    }

    fun reschedule(agendaTask: AgendaTask, newDue: TaskDue, wholeSchedule: Boolean): TaskOperation {
        val due = agendaTask.due
        if (due?.time == newDue.time) {
            return move(SeenTask(agendaTask.id, due?.date), newDue.date, wholeSchedule)
        }
        val arguments = mapOf(
            "task_id" to agendaTask.id,
            "seen_date" to due?.date?.toString(),
            "seen_time" to due?.time?.toString(),
            "new_date" to newDue.date.toString(),
            "new_time" to newDue.time?.toString(),
            "whole_schedule" to wholeSchedule,
        )
        return TaskOperation("reschedule_phone_task", arguments)
    }

    fun undoReschedule(agendaTask: AgendaTask, newDue: TaskDue): TaskOperation {
        val undoMove = undoMove(agendaTask, newDue.date)
        val due = agendaTask.due
        if (due?.time == newDue.time) {
            return undoMove
        }
        val times = mapOf("seen_time" to newDue.time?.toString(), "old_time" to due?.time?.toString())
        return TaskOperation("undo_phone_reschedule", undoMove.arguments + times)
    }

    fun describe(descriptionDraft: DescriptionDraft): TaskOperation {
        val arguments = mapOf(
            "task_id" to descriptionDraft.taskId,
            "seen_description" to descriptionDraft.opened,
            "new_description" to descriptionDraft.text.trim(),
        )
        return TaskOperation("describe_phone_task", arguments)
    }

    fun undoMove(agendaTask: AgendaTask, movedTo: LocalDate): TaskOperation {
        val schedule = agendaTask.recurrence?.schedule
        val arguments = mapOf(
            "task_id" to agendaTask.id,
            "seen_date" to movedTo.toString(),
            "old_date" to agendaTask.due?.date?.toString(),
            "old_scheduled_on" to schedule?.day?.toString(),
            "old_day_of_month" to schedule?.dayOfMonth,
        )
        return TaskOperation("undo_phone_move", arguments)
    }

    private fun completion(seenTask: SeenTask, nextChoice: NextChoice, nextDate: LocalDate?): TaskOperation {
        val arguments = mapOf(
            "completion_id" to newId(),
            "task_id" to seenTask.id,
            "seen_date" to seenTask.date?.toString(),
            "done_on" to today().toString(),
            "next_choice" to nextChoice.name,
            "next_date" to nextDate?.toString(),
        )
        return TaskOperation("complete_phone_task", arguments)
    }
}
