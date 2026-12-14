package com.example.unveilpatient.doctor.ble

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.unveilpatient.data.local.UnveilDatabase
import com.example.unveilpatient.doctor.protocol.DoctorDataRequest
import com.example.unveilpatient.doctor.protocol.DoctorSharingManager
import com.example.unveilpatient.doctor.security.UnveilCryptoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class BleViewModel : ViewModel() {

    private var repository: UnveilBleRepository? = null

    private fun getRepo(context: Context): UnveilBleRepository {
        if (repository == null) {
            repository = UnveilBleRepository(context.applicationContext)
        }
        return repository!!
    }

    fun bleState(context: Context): StateFlow<BleConnectionState> {
        return getRepo(context).bleState
    }

    fun incomingRequest(context: Context): StateFlow<DoctorDataRequest?> {
        return getRepo(context).incomingRequest
    }

    fun connectedDeviceName(context: Context): StateFlow<String?> {
        return getRepo(context).connectedDeviceName
    }

    fun isAdvertising(context: Context): StateFlow<Boolean> {
        return getRepo(context).isAdvertising
    }

    fun checkBluetooth(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                getRepo(context).checkBluetoothState()
            } catch (e: Exception) {
                // Prevent stale loading state on exception
            }
        }
    }

    fun startAdvertising(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                getRepo(context).startAdvertising()
            } catch (e: Exception) {
                // Prevent stale loading state on exception
            }
        }
    }

    fun stopAdvertising(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                getRepo(context).stopAdvertising()
            } catch (e: Exception) {
                // Prevent stale loading state on exception
            }
        }
    }

    fun disconnect(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                getRepo(context).disconnect()
            } catch (e: Exception) {
                // Prevent stale loading state on exception
            }
        }
    }

    fun rejectRequest(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                getRepo(context).rejectRequest()
            } catch (e: Exception) {
                // Handle exception
            }
        }
    }

    fun approveAndTransfer(
        context: Context,
        request: DoctorDataRequest,
        approvedCategories: List<String>,
        rejectedCategories: List<String>
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val db = UnveilDatabase.getInstance(context)
                val patient = db.patientDao().getPatient()
                val issues = db.healthIssueDao().getAllIssues().firstOrNull() ?: emptyList()
                val records = db.healthRecordDao().getAllRecords().firstOrNull() ?: emptyList()
                val journals = db.journalEntryDao().getAllEntries().firstOrNull() ?: emptyList()

                val includeProfile = approvedCategories.contains("PROFILE")
                val includeHealthIssues = approvedCategories.contains("HEALTH_ISSUES")
                val includeHealthRecords = approvedCategories.contains("HEALTH_RECORDS")
                val includeJournalEntries = approvedCategories.contains("JOURNAL_ENTRIES")
                val includeAiSummary = approvedCategories.contains("AI_SUMMARY")

                val payload = DoctorSharingManager.buildRealConsultationPayload(
                    sessionId = request.sessionId,
                    patient = patient,
                    healthIssues = issues,
                    healthRecords = records,
                    journalEntries = journals,
                    aiSummaryText = "Patient approved consultation data transfer for request ${request.requestId}",
                    includeProfile = includeProfile,
                    includeHealthIssues = includeHealthIssues,
                    includeHealthRecords = includeHealthRecords,
                    includeJournalEntries = includeJournalEntries,
                    includeAiSummary = includeAiSummary
                )

                val keyPair = UnveilCryptoManager.generateEphemeralKeyPair()
                val sessionKey = UnveilCryptoManager.deriveSessionKey(
                    keyPair.private,
                    keyPair.public.encoded,
                    "UNVEIL_SALT_V1".toByteArray(Charsets.UTF_8),
                    "UNVEIL_INFO_V1".toByteArray(Charsets.UTF_8)
                )

                val chunks = DoctorSharingManager.chunkPayload(payload, request.sessionId, sessionKey, maxChunkSize = 180)
                getRepo(context).sendDataResponse(chunks)
            } catch (e: Exception) {
                // Handle error
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        repository?.close()
        repository = null
    }
}
