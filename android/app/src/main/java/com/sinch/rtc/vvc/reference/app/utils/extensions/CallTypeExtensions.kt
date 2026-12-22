@file:OptIn(SinchBetaApi::class)

package com.sinch.rtc.vvc.reference.app.utils.extensions

import com.sinch.android.rtc.SinchBetaApi
import com.sinch.android.rtc.calling.Call
import com.sinch.android.rtc.calling.CallController
import com.sinch.android.rtc.calling.CallDetails
import com.sinch.android.rtc.calling.DialPhoneNumberOptions
import com.sinch.android.rtc.calling.DialSipOptions
import com.sinch.android.rtc.calling.DialStreamOptions
import com.sinch.android.rtc.calling.DialVoiceRelayOptions
import com.sinch.android.rtc.calling.MediaConstraints
import com.sinch.rtc.vvc.reference.app.domain.calls.CallDao
import com.sinch.rtc.vvc.reference.app.domain.calls.CallItem
import com.sinch.rtc.vvc.reference.app.domain.calls.CallType
import com.sinch.rtc.vvc.reference.app.domain.calls.parseDialOptions

fun CallItem.createSinchCall(callController: CallController, cli: String?): Call {
    val service = serviceId?.takeIf { it.isNotBlank() }
    val callerIdentifier = cli?.takeIf { it.isNotBlank() }
    val options = type.parseDialOptions(dialOptions)
    return when (type) {
        CallType.AppToPhone -> callController.callPhoneNumber(destination, cli.orEmpty())
        CallType.AppToAppAudio -> callController.callUser(destination, MediaConstraints(false))
        CallType.AppToAppVideo -> callController.callUser(destination, MediaConstraints(true))
        CallType.AppToSip -> callController.callSip(destination)
        CallType.AppToConference -> callController.callConference(destination, cli)
        CallType.DialToPhone -> callController.dialPhoneNumber(
            destination,
            (options as? DialPhoneNumberOptions ?: DialPhoneNumberOptions())
                .let { it.copy(serviceId = service ?: it.serviceId, cli = callerIdentifier ?: it.cli) }
        )
        CallType.DialToSip -> callController.dialSip(
            destination,
            (options as? DialSipOptions ?: DialSipOptions())
                .let { it.copy(serviceId = service ?: it.serviceId) }
        )
        CallType.DialToVoiceRelay -> callController.dialVoiceRelay(
            destination,
            (options as? DialVoiceRelayOptions ?: DialVoiceRelayOptions(ttsVoice = "Emma", sttLanguage = "en-GB"))
                .let { it.copy(serviceId = service ?: it.serviceId) }
        )
        CallType.DialToStream -> callController.dialStream(
            destination,
            (options as? DialStreamOptions ?: DialStreamOptions())
                .let { it.copy(serviceId = service ?: it.serviceId) }
        )
    }
}

val CallDetails.expectedType: CallType
    get() = if (this.isVideoOffered)
        CallType.AppToAppVideo else CallType.AppToAppAudio

fun CallItem.updateBasedOnSinchCall(call: Call?, dao: CallDao) {
    if (call != null) {
        dao.update(this.withUpdatedCallData(call))
    }
}
