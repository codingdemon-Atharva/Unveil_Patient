package com.example.unveilpatient.ai.model

import org.json.JSONObject
import org.json.JSONTokener
import java.util.Locale

data class StructuredObservation(
    val title: String,
    val description: String,
    val category: String,
    val dateReported: String,
    val source: String,
    val evidenceCount: Int = 1
)

data class StructuredRecurringPattern(
    val title: String,
    val description: String,
    val supportingObservationsCount: Int,
    val supportingDates: List<String>,
    val evidenceStrength: String
)

data class StructuredTrend(
    val title: String,
    val description: String,
    val trendType: TrendType,
    val intensityValue: Float?,
    val dateLabel: String
)

enum class TrendType { INCREASING, DECREASING, STABLE, UNKNOWN }

data class StructuredAssociation(
    val title: String,
    val description: String,
    val cautionNote: String
)

data class StructuredMissingInfo(
    val item: String,
    val isComplete: Boolean
)

object AiInsightParser {

    fun parseObservations(rawObservations: List<String>): List<StructuredObservation> {
        val parsedList = mutableListOf<StructuredObservation>()
        for (raw in rawObservations) {
            val trimmed = raw.trim()
            if (trimmed.isBlank() || trimmed.equals("null", ignoreCase = true)) continue

            try {
                val tokener = JSONTokener(trimmed)
                val nextVal = tokener.nextValue()
                if (nextVal is JSONObject) {
                    val title = nextVal.optString("title", nextVal.optString("name", "Clinical Observation"))
                    val desc = nextVal.optString("description", nextVal.optString("value", trimmed))
                    val cat = detectCategory(title)
                    val date = nextVal.optString("date", nextVal.optString("reportedDate", "Recent"))
                    val src = nextVal.optString("source", "Approved Journal")
                    val count = nextVal.optInt("evidenceCount", nextVal.optInt("count", 1))
                    parsedList.add(StructuredObservation(title, desc, cat, date, src, count))
                    continue
                }
            } catch (e: Exception) {
                // Not JSON, parse text normally
            }

            val parts = trimmed.split(":", limit = 2)
            val title = if (parts.size > 1) parts[0].trim().capitalizeWords() else "Observed Finding"
            val desc = if (parts.size > 1) parts[1].trim() else trimmed
            val category = detectCategory("$title $desc")
            parsedList.add(
                StructuredObservation(
                    title = title,
                    description = desc,
                    category = category,
                    dateReported = "Recent Entry",
                    source = "Approved Patient Records",
                    evidenceCount = 1
                )
            )
        }
        return parsedList
    }

    fun parseRecurringPatterns(rawPatterns: List<String>): List<StructuredRecurringPattern> {
        val parsedList = mutableListOf<StructuredRecurringPattern>()
        for (raw in rawPatterns) {
            val trimmed = raw.trim()
            if (trimmed.isBlank() || trimmed.equals("null", ignoreCase = true)) continue

            try {
                val tokener = JSONTokener(trimmed)
                val nextVal = tokener.nextValue()
                if (nextVal is JSONObject) {
                    val title = nextVal.optString("title", "Recurring Pattern")
                    val desc = nextVal.optString("description", trimmed)
                    val count = nextVal.optInt("supportingObservationsCount", nextVal.optInt("count", 2))
                    val datesArray = nextVal.optJSONArray("supportingDates")
                    val dates = mutableListOf<String>()
                    if (datesArray != null) {
                        for (i in 0 until datesArray.length()) {
                            dates.add(datesArray.optString(i))
                        }
                    }
                    val strength = nextVal.optString("evidenceStrength", "Moderate Evidence")
                    parsedList.add(StructuredRecurringPattern(title, desc, count, dates, strength))
                    continue
                }
            } catch (e: Exception) {
                // Not JSON
            }

            val parts = trimmed.split(":", limit = 2)
            val title = if (parts.size > 1) parts[0].trim().capitalizeWords() else "Observed Pattern"
            val desc = if (parts.size > 1) parts[1].trim() else trimmed
            parsedList.add(
                StructuredRecurringPattern(
                    title = title,
                    description = desc,
                    supportingObservationsCount = 2,
                    supportingDates = listOf("Recent entries"),
                    evidenceStrength = "Moderate Evidence (Multiple Entries)"
                )
            )
        }
        return parsedList
    }

    fun parseTrends(rawTrends: List<String>): List<StructuredTrend> {
        val parsedList = mutableListOf<StructuredTrend>()
        for (raw in rawTrends) {
            val trimmed = raw.trim()
            if (trimmed.isBlank() || trimmed.equals("null", ignoreCase = true)) continue

            val lower = trimmed.lowercase()
            val trendType = when {
                lower.contains("increas") || lower.contains("higher") || lower.contains("spike") -> TrendType.INCREASING
                lower.contains("decreas") || lower.contains("lower") || lower.contains("drop") -> TrendType.DECREASING
                lower.contains("stable") || lower.contains("consistent") || lower.contains("maintained") -> TrendType.STABLE
                else -> TrendType.UNKNOWN
            }

            val parts = trimmed.split(":", limit = 2)
            val title = if (parts.size > 1) parts[0].trim().capitalizeWords() else "Intensity & Frequency Trend"
            val desc = if (parts.size > 1) parts[1].trim() else trimmed

            val intensityMatch = Regex("([0-9]+(?:\\.[0-9]*)?)/10").find(desc)
            val intensity = intensityMatch?.groupValues?.get(1)?.toFloatOrNull()

            parsedList.add(
                StructuredTrend(
                    title = title,
                    description = desc,
                    trendType = trendType,
                    intensityValue = intensity,
                    dateLabel = "Chronological Span"
                )
            )
        }
        return parsedList
    }

    fun parseAssociations(rawAssociations: List<String>): List<StructuredAssociation> {
        return rawAssociations.filter { it.isNotBlank() && !it.equals("null", ignoreCase = true) }.map { raw ->
            val parts = raw.split("Note:", ignoreCase = true)
            val main = parts[0].trim()
            val caution = if (parts.size > 1) parts[1].trim() else "Note: Co-occurrence timing reflects temporal correlation, not direct causation. Professional clinical review required."
            StructuredAssociation(
                title = "Concurrent Timing Association",
                description = main,
                cautionNote = caution
            )
        }
    }

    fun parseMissingInfo(rawUncertainties: List<String>): List<StructuredMissingInfo> {
        return rawUncertainties.filter { it.isNotBlank() && !it.equals("null", ignoreCase = true) }.map { raw ->
            StructuredMissingInfo(
                item = raw,
                isComplete = false
            )
        }
    }

    private fun detectCategory(text: String): String {
        val lower = text.lowercase()
        return when {
            lower.contains("age") || lower.contains("gender") || lower.contains("occupation") || lower.contains("location") || lower.contains("marital") || lower.contains("registration") || lower.contains("name") -> "Personal Info"
            lower.contains("concern") || lower.contains("body system") || lower.contains("general health") || lower.contains("sleep") || lower.contains("stress") || lower.contains("appetite") || lower.contains("complaint") || lower.contains("menstrual") || lower.contains("health") -> "General Health"
            lower.contains("journal") || lower.contains("entry") -> "Journal Entries"
            lower.contains("record") || lower.contains("lab") || lower.contains("blood") || lower.contains("medical") -> "Health Records"
            else -> "General Health"
        }
    }

    private fun String.capitalizeWords(): String {
        return split(" ").joinToString(" ") { word ->
            word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
        }
    }
}
