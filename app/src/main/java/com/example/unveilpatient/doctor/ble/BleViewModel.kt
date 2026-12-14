package com.example.unveilpatient.doctor.ble

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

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

    fun connectedDeviceName(context: Context): StateFlow<String?> {
        return getRepo(context).connectedDeviceName
    }

    fun isAdvertising(context: Context): StateFlow<Boolean> {
        return getRepo(context).isAdvertising
    }

    fun checkBluetooth(context: Context): Boolean {
        return getRepo(context).checkBluetoothState()
    }

    fun startAdvertising(context: Context) {
        getRepo(context).startAdvertising()
    }

    fun stopAdvertising(context: Context) {
        getRepo(context).stopAdvertising()
    }

    fun disconnect(context: Context) {
        getRepo(context).disconnect()
    }

    override fun onCleared() {
        super.onCleared()
        repository?.close()
        repository = null
    }
}
