package org.example.ui.components

import org.example.domain.model.Cell
import org.example.domain.model.Incident
import org.example.domain.model.IncidentStatus
import org.example.domain.model.IncidentType
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Название предприятия в подписях макета. Приложение пока работает с одной птицефабрикой. */
const val FACTORY_NAME = "Птицефабрика №1"

/** Подпись ячейки в стиле макета: корпус + код «A-6». */
data class CellLabel(val building: String, val code: String)

/**
 * Корпуса — это группы ячеек по factory_id (в порядке появления),
 * буква кода — порядковый номер корпуса (A, B, C…).
 */
object CellNaming {
    fun groups(cells: List<Cell>): List<Pair<String, List<Cell>>> =
        cells.groupBy { it.factoryId }.values
            .mapIndexed { index, group -> "Корпус ${index + 1}" to group.sortedBy { it.number } }

    fun labels(cells: List<Cell>): Map<String, CellLabel> {
        val result = mutableMapOf<String, CellLabel>()
        cells.groupBy { it.factoryId }.values.forEachIndexed { index, group ->
            val letter = ('A' + index).toString()
            group.forEach { cell -> result[cell.id] = CellLabel("Корпус ${index + 1}", "$letter-${cell.number}") }
        }
        return result
    }
}

/** Состояние ячейки на сетке. */
enum class CellState(val label: String) { Ok("Норма"), Warning("Внимание"), Incident("Инцидент"), Unchecked("Ожидает") }

fun cellState(cell: Cell, activeIncidents: List<Incident>): CellState {
    val incidents = activeIncidents.filter { it.cellId == cell.id && it.status != IncidentStatus.RESOLVED }
    if (incidents.any { severityOf(it.type) == Severity.Critical }) return CellState.Incident
    if (incidents.isNotEmpty()) return CellState.Warning
    return when (cell.status.lowercase()) {
        "ok", "normal", "occupied" -> CellState.Ok
        "warning", "attention" -> CellState.Warning
        "incident", "alarm", "problem" -> CellState.Incident
        else -> CellState.Unchecked
    }
}

/**
 * Критичность инцидента. В БД отдельного поля нет, поэтому выводится из типа:
 * посторонние предметы и поломки — критично, поилки и свет — внимание, остальное — низкая.
 */
enum class Severity(val label: String, val tone: BadgeTone) {
    Critical("Критично", BadgeTone.Danger),
    Warning("Внимание", BadgeTone.Warning),
    Low("Низкая", BadgeTone.Neutral),
}

fun severityOf(type: IncidentType): Severity = when (type) {
    IncidentType.FOREIGN_OBJECT, IncidentType.EQUIPMENT_FAILURE, IncidentType.ROOM_DAMAGE -> Severity.Critical
    IncidentType.DRINKER_ISSUE, IncidentType.LIGHTING -> Severity.Warning
    IncidentType.CHICKEN_BEHAVIOR, IncidentType.OTHER -> Severity.Low
}

fun parseTimestamp(value: String?): Instant? {
    if (value.isNullOrBlank()) return null
    return runCatching { OffsetDateTime.parse(value).toInstant() }.getOrNull()
        ?: runCatching { Instant.parse(value) }.getOrNull()
        ?: runCatching { LocalDateTime.parse(value.replace(' ', 'T')).atZone(ZoneId.systemDefault()).toInstant() }.getOrNull()
}

/** «5 мин назад», «1 ч назад», «вчера» — для карточек. */
fun timeAgo(value: String?, now: Instant = Instant.now()): String {
    val at = parseTimestamp(value) ?: return ""
    val minutes = Duration.between(at, now).toMinutes().coerceAtLeast(0)
    return when {
        minutes < 1 -> "только что"
        minutes < 60 -> "$minutes мин назад"
        minutes < 24 * 60 -> "${minutes / 60} ч назад"
        minutes < 48 * 60 -> "вчера"
        else -> "${minutes / (24 * 60)} дн назад"
    }
}

/** Короткая форма для оповещений: «5 мин», «2 ч». */
fun timeShort(value: String?, now: Instant = Instant.now()): String {
    val at = parseTimestamp(value) ?: return ""
    val minutes = Duration.between(at, now).toMinutes().coerceAtLeast(0)
    return when {
        minutes < 1 -> "сейчас"
        minutes < 60 -> "$minutes мин"
        minutes < 24 * 60 -> "${minutes / 60} ч"
        else -> "${minutes / (24 * 60)} дн"
    }
}

fun formatDateTime(value: String?): String {
    val at = parseTimestamp(value) ?: return value ?: "—"
    return DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(ZoneId.systemDefault()).format(at)
}

/** Подпись роли из профиля. */
fun roleLabel(role: String?): String {
    val value = role?.trim().orEmpty()
    return when (value.lowercase()) {
        "operator" -> "Ремонтник"
        "inspector" -> "Оператор"
        "executor", "worker", "performer" -> "Исполнитель"
        "admin", "administrator" -> "Администратор"
        "" -> "Сотрудник"
        else -> value.replaceFirstChar { it.uppercase() }
    }
}
