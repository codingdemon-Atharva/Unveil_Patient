package com.example.unveilpatient.ai.preprocessing

import com.example.unveilpatient.data.local.HealthRecordEntity
import com.example.unveilpatient.data.local.JournalEntryEntity
import com.example.unveilpatient.data.local.PatientEntity
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

data class PreparedPatientData(
    val name: String,
    val age: Int,
    val gender: String,
    val registrationType: String,
    val mainConcern: String,
    val bodySystems: List<String>,
    val questionnaire: Map<String, String>,
    val approvedJournalEntries: List<JournalEntryEntity>,
    val approvedHealthRecords: List<HealthRecordEntity>
)

object PatientDataPreprocessor {

    fun prepare(
        patient: PatientEntity,
        approvedEntries: List<JournalEntryEntity>,
        approvedHealthRecords: List<HealthRecordEntity>
    ): PreparedPatientData {

        val bodySystems = try {
            val array = JSONArray(patient.bodySystemsJson)
            List(array.length()) { index -> array.optString(index) }
        } catch (e: Exception) {
            emptyList()
        }

        val questionnaire = try {
            val parsed = JSONTokener(patient.questionnaireJson).nextValue()
            val map = mutableMapOf<String, String>()
            when (parsed) {
                is JSONObject -> {
                    flattenJsonObject("", parsed, map)
                }
            }
            map
        } catch (e: Exception) {
            emptyMap()
        }

        val sortedApprovedEntries = approvedEntries.sortedBy { it.entryDate }
        val sortedApprovedRecords = approvedHealthRecords.sortedBy { it.recordDate }

        return PreparedPatientData(
            name = patient.name,
            age = patient.age,
            gender = patient.gender,
            registrationType = patient.registrationType,
            mainConcern = patient.mainConcern,
            bodySystems = bodySystems,
            questionnaire = questionnaire,
            approvedJournalEntries = sortedApprovedEntries,
            approvedHealthRecords = sortedApprovedRecords
        )
    }

    private fun flattenJsonObject(prefix: String, jsonObject: JSONObject, targetMap: MutableMap<String, String>) {
        val keys = jsonObject.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = jsonObject.opt(key)
            val fullKey = if (prefix.isBlank()) key else "$prefix.$key"
            when (value) {
                is JSONObject -> {
                    flattenJsonObject(fullKey, value, targetMap)
                }
                is JSONArray -> {
                    val list = mutableListOf<String>()
                    for (i in 0 until value.length()) {
                        list.add(value.opt(i)?.toString() ?: "")
                    }
                    val joined = list.filter { it.isNotBlank() }.joinToString(", ")
                    if (joined.isNotBlank()) {
                        targetMap[fullKey] = joined
                    }
                }
                else -> {
                    val strVal = value?.toString() ?: ""
                    if (strVal.isNotBlank() && strVal != "null") {
                        targetMap[fullKey] = strVal
                    }
                }
            }
        }
    }
}
