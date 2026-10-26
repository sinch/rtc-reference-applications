package com.sinch.rtc.vvc.reference.app.domain.calls

import android.Manifest
import android.content.Context
import android.os.Build
import com.sinch.rtc.vvc.reference.app.R

enum class CallType {
    AppToPhone,
    AppToAppAudio,
    AppToAppVideo,
    AppToSip,
    AppToConference,
    DialToPhone,
    DialToSip,
    DialToVoiceRelay,
    DialToStream,
}

val dialCallTypes: List<CallType> = listOf(
    CallType.DialToPhone,
    CallType.DialToSip,
    CallType.DialToVoiceRelay,
    CallType.DialToStream
)

val CallType.isDial: Boolean get() = this in dialCallTypes

fun CallType.newCallLabel(context: Context): String {
    val resource = when (this) {
        CallType.AppToPhone -> R.string.call_app_to_phone
        CallType.AppToAppAudio -> R.string.call_app_to_app_audio
        CallType.AppToAppVideo -> R.string.call_app_to_app_video
        CallType.AppToSip -> R.string.call_app_to_sip
        CallType.AppToConference -> R.string.call_app_to_conference
        CallType.DialToPhone -> R.string.call_dial_to_phone
        CallType.DialToSip -> R.string.call_dial_to_sip
        CallType.DialToVoiceRelay -> R.string.call_dial_to_voice_relay
        CallType.DialToStream -> R.string.call_dial_to_stream
    }
    return context.getString(resource)

}

val CallType.requiredPermissions: List<String>
    get() {
        // Needed as Automatic Audio Routing (AAR) is enabled by default
        val bluetoothPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            Manifest.permission.BLUETOOTH_CONNECT else Manifest.permission.BLUETOOTH
        return when (this) {
            CallType.AppToPhone,
            CallType.AppToAppAudio,
            CallType.AppToSip,
            CallType.AppToConference,
            CallType.DialToPhone,
            CallType.DialToSip,
            CallType.DialToVoiceRelay,
            CallType.DialToStream -> listOf(
                Manifest.permission.RECORD_AUDIO,
                bluetoothPermission
            )
            CallType.AppToAppVideo -> listOf(
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.CAMERA,
                bluetoothPermission
            )
        }
    }
