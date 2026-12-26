package com.znaky.core.domain.exam

/** The two clocks of an exam: one counts the time left, the other dates the attempt in the history. */
interface ExamClock {
    /** Milliseconds since the phone was switched on, sleep included: changing the date and time does not move it. */
    fun elapsedMillis(): Long

    /** Calendar time; only for dates, never for the time left. */
    fun wallMillis(): Long

    /** Number of this start of the phone: [elapsedMillis] of another start cannot be compared with this one. */
    fun bootId(): Int
}
