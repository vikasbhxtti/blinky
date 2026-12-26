package com.thumbmiles.app.facts

import java.time.LocalDate

/** A question to answer every few reels, and something better to do. */
data class Nudge(val question: String, val suggestion: String)

data class Quote(val text: String, val author: String)

val nudges = listOf(
    Nudge("Is this worth your day?", "A ten minute walk would feel better than the next ten reels."),
    Nudge("Had any water lately?", "Go and drink a glass. The reels will still be here."),
    Nudge("Remember the last three?", "If not, they probably weren't worth the time."),
    Nudge("What did you open this for?", "If you've forgotten, that's a good sign to close it."),
    Nudge("Could you use a stretch?", "Stand up, roll your shoulders and look out of a window."),
    Nudge("Who haven't you called?", "Two minutes with a friend beats twenty with strangers."),
    Nudge("Are you still enjoying it?", "Stop while it's fun, not once it's a habit."),
    Nudge("How do your eyes feel?", "Look at something far away for twenty seconds."),
    Nudge("What else is on today?", "Pick the smallest thing on your list and do it now."),
    Nudge("Would you do that again?", "That's how long the next lot will take, too."),
)

/** All long out of copyright. The Latin ones are translated here. */
val quotes = listOf(
    Quote("We are not given a short life. We make it short.", "Seneca"),
    Quote("Lost time is never found again.", "Benjamin Franklin"),
    Quote("I wasted time, and now doth time waste me.", "Shakespeare, Richard II"),
    Quote("Everything else belongs to others. Only time is ours.", "Seneca"),
    Quote("Even as we speak, jealous time has fled.", "Horace"),
)

fun nudgeFor(reminder: Reminder, day: LocalDate = LocalDate.now()) = nudges.pick(reminder, day)
fun quoteFor(reminder: Reminder, day: LocalDate = LocalDate.now()) = quotes.pick(reminder, day)

/** Never the same one twice running, and a different place to start each day. */
private fun <T> List<T>.pick(reminder: Reminder, day: LocalDate): T =
    this[Math.floorMod(day.toEpochDay() * 3 + reminder.timesReached, size)]
