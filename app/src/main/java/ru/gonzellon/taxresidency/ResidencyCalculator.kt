package ru.gonzellon.taxresidency

import java.time.LocalDate

data class Trip(
    val entryDate: LocalDate,
    val exitDate: LocalDate? = null
)

object ResidencyCalculator {

    fun countDays(
        trips: List<Trip>,
        from: LocalDate,
        to: LocalDate,
        today: LocalDate = LocalDate.now()
    ): Int {
        if (from.isAfter(to)) return 0

        val intervals = trips.mapNotNull { trip ->
            val start = maxOf(trip.entryDate, from)
            val end = minOf(trip.exitDate ?: today, to, today)

            if (start.isAfter(end)) null else start to end
        }.sortedBy { it.first }

        if (intervals.isEmpty()) return 0

        var currentStart = intervals.first().first
        var currentEnd = intervals.first().second
        var totalDays = 0

        for (interval in intervals.drop(1)) {
            val start = interval.first
            val end = interval.second

            if (!start.isAfter(currentEnd.plusDays(1))) {
                if (end.isAfter(currentEnd)) {
                    currentEnd = end
                }
            } else {
                totalDays += daysInclusive(currentStart, currentEnd)
                currentStart = start
                currentEnd = end
            }
        }

        totalDays += daysInclusive(currentStart, currentEnd)
        return totalDays
    }

    private fun daysInclusive(
        start: LocalDate,
        end: LocalDate
    ): Int {
        return (end.toEpochDay() - start.toEpochDay() + 1).toInt()
    }

    fun rolling12Months(
        trips: List<Trip>,
        today: LocalDate = LocalDate.now()
    ): Int {
        val from = today.minusMonths(12).plusDays(1)
        return countDays(trips, from, today, today)
    }

    fun calendarYear(
        trips: List<Trip>,
        year: Int,
        today: LocalDate = LocalDate.now()
    ): Int {
        val from = LocalDate.of(year, 1, 1)
        val to = minOf(LocalDate.of(year, 12, 31), today)
        return countDays(trips, from, to, today)
    }

    fun forecastDays(
        trips: List<Trip>,
        from: LocalDate,
        to: LocalDate
    ): Int {
        if (from.isAfter(to)) return 0

        val intervals = trips.mapNotNull { trip ->
            val start = maxOf(trip.entryDate, from)
            val end = minOf(trip.exitDate ?: to, to)

            if (start.isAfter(end)) null else start to end
        }.sortedBy { it.first }

        if (intervals.isEmpty()) return 0

        var currentStart = intervals.first().first
        var currentEnd = intervals.first().second
        var totalDays = 0

        for (interval in intervals.drop(1)) {
            val start = interval.first
            val end = interval.second

            if (!start.isAfter(currentEnd.plusDays(1))) {
                if (end.isAfter(currentEnd)) currentEnd = end
            } else {
                totalDays += daysInclusive(currentStart, currentEnd)
                currentStart = start
                currentEnd = end
            }
        }

        totalDays += daysInclusive(currentStart, currentEnd)
        return totalDays
    }

    fun forecastRolling12Months(
        trips: List<Trip>,
        targetDate: LocalDate
    ): Int {
        val from = targetDate.minusMonths(12).plusDays(1)
        return forecastDays(trips, from, targetDate)
    }

    fun forecastCalendarYear(
        trips: List<Trip>,
        year: Int
    ): Int {
        return forecastDays(
            trips,
            LocalDate.of(year, 1, 1),
            LocalDate.of(year, 12, 31)
        )
    }
}
