package ru.gonzellon.taxresidency

import android.content.Context
import java.time.LocalDate

private const val PREFS_NAME = "residency_data"
private const val TRIPS_KEY = "trips"
private const val PLANNED_TRIPS_KEY = "planned_trips"

fun loadTrips(context: Context): List<Trip> {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val data = prefs.getString(TRIPS_KEY, "") ?: ""

    return data.lines().mapNotNull { line ->
        if (line.isBlank()) return@mapNotNull null

        runCatching {
            val parts = line.split("|")
            Trip(
                entryDate = LocalDate.parse(parts[0]),
                exitDate = parts.getOrNull(1)
                    ?.takeIf { it.isNotBlank() }
                    ?.let { LocalDate.parse(it) }
            )
        }.getOrNull()
    }
}

fun saveTrips(context: Context, trips: List<Trip>) {
    val data = trips.joinToString("\n") { trip ->
        "${trip.entryDate}|${trip.exitDate ?: ""}"
    }

    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(TRIPS_KEY, data)
        .apply()
}


fun loadPlannedTrips(context: Context): List<Trip> {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val data = prefs.getString(PLANNED_TRIPS_KEY, "") ?: ""

    return data.lines().mapNotNull { line ->
        if (line.isBlank()) return@mapNotNull null
        runCatching {
            val parts = line.split("|")
            Trip(
                entryDate = LocalDate.parse(parts[0]),
                exitDate = parts.getOrNull(1)
                    ?.takeIf { it.isNotBlank() }
                    ?.let { LocalDate.parse(it) }
            )
        }.getOrNull()
    }
}

fun savePlannedTrips(context: Context, trips: List<Trip>) {
    val data = trips.joinToString("\n") { trip ->
        "${trip.entryDate}|${trip.exitDate ?: ""}"
    }
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(PLANNED_TRIPS_KEY, data)
        .apply()
}
