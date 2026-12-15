package com.example.unveilpatient.doctor.ble

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unveil.core.protocol.ClinicQrPayloadV2
import com.unveil.core.protocol.DoctorTakeHomePlanV2
import com.unveil.core.protocol.MaskedBriefingV2
import com.unveil.core.protocol.WipeReceiptV2
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class BleViewModel : ViewModel() {

    private var repository: UnveilBleRepository? = null

    private fun getRepo(context: Context): UnveilBleRepository {
        if (repository == null) {
            repository = UnveilBleRepository(context.applicationContext)
        }
        return repository!!
    }

    fun bleState(context: Context): StateFlow<BleConnectionState> = getRepo(context).bleState
    fun connectedDeviceName(context: Context): StateFlow<String?> = getRepo(context).connectedDeviceName
    fun isAdvertising(context: Context): StateFlow<Boolean> = getRepo(context).isAdvertising
    fun transferProgressPct(context: Context): StateFlow<Float> = getRepo(context).transferProgressPct
    fun activeTrustMatchCode(context: Context): StateFlow<String?> = getRepo(context).activeTrustMatchCode
    fun receivedTakeHomePlan(context: Context): StateFlow<DoctorTakeHomePlanV2?> = getRepo(context).receivedTakeHomePlan
    fun receivedWipeReceipt(context: Context): StateFlow<WipeReceiptV2?> = getRepo(context).receivedWipeReceipt
    fun statusDetail(context: Context): StateFlow<String?> = getRepo(context).statusDetail

    fun checkBluetooth(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { getRepo(context).checkBluetoothState() }
        }
    }

    fun startAdvertising(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { getRepo(context).startAdvertising() }
        }
    }

    fun stopAdvertising(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { getRepo(context).stopAdvertising() }
        }
    }

    fun disconnect(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { getRepo(context).disconnect() }
        }
    }

    fun pushMaskedBriefing(
        context: Context,
        clinicQr: ClinicQrPayloadV2?,
        briefing: MaskedBriefingV2,
        onComplete: (Result<UnveilBleRepository.PushOutcome>) -> Unit = {}
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = getRepo(context).pushMaskedBriefingV2(clinicQr, briefing)
            onComplete(result)
        }
    }

    override fun onCleared() {
        super.onCleared()
        repository?.close()
        repository = null
    }
}
