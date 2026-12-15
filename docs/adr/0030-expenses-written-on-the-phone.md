# 0030. Expenses written on the phone

- Status: Accepted
- Date: 2026-12-14

## Context

An expense is easiest to note right after paying, away from the computer and sometimes without internet. The computer already reads one typed sentence such as "lidl 80 food". Finance data is private, and a phone can be lost.

## Considered options

1. A full finance module on the phone, with accounts, balances and history.
2. The phone reads the sentence itself and adds a finished operation.
3. The phone only hands over the sentence, and the computer reads it and asks to confirm.

## Decision

- Option 3. The phone app HomeApp gets a second module, not a separate app. A connected phone (ADR-0028) calls one new function, `add_phone_expense`, with the sentence, the day and an id made on the phone.
- The phone never receives accounts, balances or history. It may read back only the sentences still waiting to be checked, through `waiting_phone_expenses`, to show them without any action on them.
- Sentences wait in `finance.phone_expense`. The page "To check" shows how each was understood and adds the finished ones with one click. An operation takes the id of its sentence, so a repeated delivery cannot add it twice.
- Without internet the sentence stays on the phone and is sent in the background later. The phone remembers the last 20 sent sentences.
- At most 300 sentences of 300 characters wait in the database. Over the limit the phone gets `too_many` and keeps the rest.
- Speech is turned into text by the recogniser of the phone system; the app only gets the text.
- Modules can be hidden in the settings of the phone app; one always stays. Finance is hidden until it is switched on there.

## Consequences

- The phone needs finance on the computer in a version with this function. With an older one it says so and keeps the expenses.
- The previous finance version works with the new database and ignores the waiting sentences.
- An expense from the phone is not in the summaries until it is confirmed on the computer.
