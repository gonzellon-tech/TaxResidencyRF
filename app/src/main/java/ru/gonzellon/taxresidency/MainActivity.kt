package ru.gonzellon.taxresidency

import android.app.DatePickerDialog
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                AppNavigation()
            }
        }
    }
}


@Composable
fun AppNavigation() {
    var selectedTab by remember { mutableStateOf(0) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = {},
                    label = { Text("Расчёт") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {},
                    label = { Text("Планирование") }
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (selectedTab == 0) {
                ResidencyScreen()
            } else {
                PlanningScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanningScreen() {
    val context = LocalContext.current
    val today = LocalDate.now()
    val formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")

    val actualTrips = remember(context) { loadTrips(context) }

    val plannedTrips = remember(context) {
        mutableStateListOf<Trip>().apply {
            addAll(loadPlannedTrips(context))
        }
    }

    var entryDate by remember { mutableStateOf<LocalDate?>(null) }
    var exitDate by remember { mutableStateOf<LocalDate?>(null) }
    var targetDate by remember { mutableStateOf(today) }
    var selectedYear by remember { mutableIntStateOf(today.year) }
    var yearMenuExpanded by remember { mutableStateOf(false) }

    val forecastTrips = actualTrips.map { trip ->
        if (trip.exitDate == null) trip.copy(exitDate = today) else trip
    } + plannedTrips.toList()

    val dateDays = ResidencyCalculator.forecastRolling12Months(
        forecastTrips,
        targetDate
    )

    val yearDays = ResidencyCalculator.forecastCalendarYear(
        forecastTrips,
        selectedYear
    )

    fun pickDate(initial: LocalDate, onSelected: (LocalDate) -> Unit) {
        DatePickerDialog(
            context,
            { _, year, month, day ->
                onSelected(LocalDate.of(year, month + 1, day))
            },
            initial.year,
            initial.monthValue - 1,
            initial.dayOfMonth
        ).show()
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Планирование") })
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    "Планирование поездок в Россию",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    "Будущие поездки учитываются отдельно от истории.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                Text(
                    "Прогноз на конкретную дату",
                    style = MaterialTheme.typography.titleLarge
                )
                OutlinedButton(
                    onClick = {
                        pickDate(targetDate) { targetDate = it }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Дата: ${targetDate.format(formatter)}")
                }
                DayCard(
                    title = "Последние 12 месяцев на выбранную дату",
                    days = dateDays
                )
            }

            item {
                HorizontalDivider()
                Text(
                    "Прогноз за календарный год",
                    style = MaterialTheme.typography.titleLarge
                )
                Box {
                    OutlinedButton(
                        onClick = { yearMenuExpanded = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Выбранный год: $selectedYear")
                    }
                    DropdownMenu(
                        expanded = yearMenuExpanded,
                        onDismissRequest = { yearMenuExpanded = false }
                    ) {
                        (today.year - 2..today.year + 10).forEach { year ->
                            DropdownMenuItem(
                                text = { Text(year.toString()) },
                                onClick = {
                                    selectedYear = year
                                    yearMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                DayCard(
                    title = "Дни пребывания за $selectedYear год",
                    days = yearDays
                )
            }

            item {
                HorizontalDivider()
                Text(
                    "Добавить будущую поездку",
                    style = MaterialTheme.typography.titleLarge
                )
                OutlinedButton(
                    onClick = {
                        pickDate(entryDate ?: today) { entryDate = it }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Дата въезда: ${entryDate?.format(formatter) ?: "Выбрать"}")
                }
                OutlinedButton(
                    onClick = {
                        pickDate(exitDate ?: entryDate ?: today) { exitDate = it }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Дата выезда: ${exitDate?.format(formatter) ?: "Выбрать"}")
                }
                if (entryDate != null && exitDate != null &&
                    !exitDate!!.isBefore(entryDate)
                ) {
                    val days = ChronoUnit.DAYS.between(
                        entryDate,
                        exitDate
                    ).toInt() + 1

                    Text(
                        "Продолжительность поездки: $days дн.",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Button(
                    onClick = {
                        val start = entryDate
                        val end = exitDate

                        if (start != null && end != null &&
                            !start.isBefore(today) && !end.isBefore(start)
                        ) {
                            plannedTrips.add(Trip(start, end))
                            savePlannedTrips(context, plannedTrips)
                            entryDate = null
                            exitDate = null
                        }
                    },
                    enabled = entryDate != null &&
                        exitDate != null &&
                        !entryDate!!.isBefore(today) &&
                        !exitDate!!.isBefore(entryDate),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Добавить поездку в план")
                }
            }

            item {
                Text(
                    "Запланированные поездки",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            if (plannedTrips.isEmpty()) {
                item {
                    Text(
                        "Пока будущих поездок нет",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                itemsIndexed(plannedTrips) { index, trip ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Въезд: ${trip.entryDate.format(formatter)}")
                                Text("Выезд: ${trip.exitDate?.format(formatter) ?: "Не указан"}")
                                trip.exitDate?.let { end ->
                                    val days = ChronoUnit.DAYS.between(
                                        trip.entryDate,
                                        end
                                    ).toInt() + 1
                                    Text("Продолжительность: $days дн.")
                                }
                            }
                            TextButton(
                                onClick = {
                                    plannedTrips.removeAt(index)
                                    savePlannedTrips(context, plannedTrips)
                                }
                            ) {
                                Text("Удалить")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResidencyScreen() {
    val context = LocalContext.current
    val today = LocalDate.now()
    val formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")
    val trips = remember(context) {
        mutableStateListOf<Trip>().apply {
            addAll(loadTrips(context))
        }
    }

    var entryDate by remember { mutableStateOf<LocalDate?>(null) }
    var exitDate by remember { mutableStateOf<LocalDate?>(null) }
    var currentlyInRussia by remember { mutableStateOf(false) }

    val effectiveTrips = trips.toList().let { list ->
        if (currentlyInRussia && entryDate != null) {
            list + Trip(entryDate!!, null)
        } else list
    }

    val rollingDays = ResidencyCalculator.rolling12Months(effectiveTrips, today)
    val yearDays = ResidencyCalculator.calendarYear(effectiveTrips, today.year, today)

    fun pickDate(initial: LocalDate, onSelected: (LocalDate) -> Unit) {
        DatePickerDialog(
            context,
            { _, year, month, day ->
                onSelected(LocalDate.of(year, month + 1, day))
            },
            initial.year,
            initial.monthValue - 1,
            initial.dayOfMonth
        ).show()
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Резидент РФ") })
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    "Расчёт дней пребывания в России",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    "Дата расчёта: ${today.format(formatter)}",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            item {
                DayCard(
                    title = "Последние 12 месяцев",
                    days = rollingDays
                )
            }

            item {
                DayCard(
                    title = "Текущий календарный год (${today.year})",
                    days = yearDays
                )
            }

            item {
                HorizontalDivider()
                Text("Добавить поездку", style = MaterialTheme.typography.titleLarge)
            }

            item {
                OutlinedButton(
                    onClick = {
                        pickDate(today) { entryDate = it }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Дата въезда: ${entryDate?.format(formatter) ?: "Выбрать"}")
                }

                Spacer(Modifier.height(8.dp))

                OutlinedButton(
                    onClick = {
                        pickDate(entryDate ?: today) { exitDate = it }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Дата выезда: ${exitDate?.format(formatter) ?: "Выбрать"}")
                }

                Spacer(Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = currentlyInRussia,
                        onCheckedChange = { currentlyInRussia = it }
                    )
                    Text("Сейчас нахожусь в России")
                }

                Button(
                    onClick = {
                        val start = entryDate
                        val end = if (currentlyInRussia) null else exitDate

                        if (start != null &&
                            (currentlyInRussia || (end != null && !end.isBefore(start)))
                        ) {
                            trips.add(Trip(start, end))
                            saveTrips(context, trips)
                            entryDate = null
                            exitDate = null
                            currentlyInRussia = false
                        }
                    },
                    enabled = entryDate != null &&
                        (currentlyInRussia || (exitDate != null && !exitDate!!.isBefore(entryDate))),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Добавить поездку")
                }
            }

            item {
                Text("История поездок", style = MaterialTheme.typography.titleLarge)
            }

            if (trips.isEmpty()) {
                item {
                    Text("Пока поездок нет", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                itemsIndexed(trips) { index, trip ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Въезд: ${trip.entryDate.format(formatter)}")
                                Text(
                                    "Выезд: ${trip.exitDate?.format(formatter) ?: "Не указан"}"
                                )
                            }
                            if (trip.exitDate == null) {
                                TextButton(onClick = {
                                    DatePickerDialog(
                                        context,
                                        { _, year, month, day ->
                                            val selected = LocalDate.of(year, month + 1, day)
                                            if (!selected.isBefore(trip.entryDate) &&
                                                !selected.isAfter(today)
                                            ) {
                                                trips[index] = trip.copy(exitDate = selected)
                                                saveTrips(context, trips)
                                            }
                                        },
                                        today.year,
                                        today.monthValue - 1,
                                        today.dayOfMonth
                                    ).show()
                                }) {
                                    Text("Указать выезд")
                                }
                            }

                            TextButton(onClick = {
                                trips.removeAt(index)
                                saveTrips(context, trips)
                            }) {
                                Text("Удалить")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DayCard(title: String, days: Int) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                "$days дней",
                style = MaterialTheme.typography.headlineMedium
            )
            LinearProgressIndicator(
                progress = { (days / 183f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                if (days >= 183) "Достигнут порог 183 дней"
                else "До 183 дней осталось ${183 - days}",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
