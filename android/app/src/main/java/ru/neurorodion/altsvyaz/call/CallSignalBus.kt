package ru.neurorodion.altsvyaz.call

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import org.json.JSONObject

/** Одно входящее WebRTC-событие сигнализации (offer / answer / ice). */
data class CallSignal(
    val type: String,
    val json: JSONObject,
    val id: Long,
)

/**
 * Шина входящих WebRTC-сигналов от сервера (WebSocket → MainApp → CallScreen).
 * replay = 48, чтобы offer/answer/ice, пришедшие до открытия экрана звонка,
 * не потерялись (например, вызываемый принял звонок чуть позже offer).
 */
object CallSignalBus {
    private val _signals = MutableSharedFlow<CallSignal>(replay = 48, extraBufferCapacity = 32)
    val signals: SharedFlow<CallSignal> = _signals

    fun emit(type: String, json: JSONObject) {
        _signals.tryEmit(CallSignal(type, json, json.optLong("id", 0L)))
    }
}
