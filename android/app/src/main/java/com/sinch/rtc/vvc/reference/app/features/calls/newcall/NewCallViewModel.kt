package com.sinch.rtc.vvc.reference.app.features.calls.newcall

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.map
import com.sinch.rtc.vvc.reference.app.domain.AppConfig
import com.sinch.rtc.vvc.reference.app.domain.calls.CallDao
import com.sinch.rtc.vvc.reference.app.domain.calls.CallItem
import com.sinch.rtc.vvc.reference.app.domain.calls.CallType
import com.sinch.rtc.vvc.reference.app.domain.calls.dialCallTypes
import com.sinch.rtc.vvc.reference.app.domain.calls.dialOptionsErrorOrNull
import com.sinch.rtc.vvc.reference.app.domain.calls.insertAndGetWithGeneratedId
import com.sinch.rtc.vvc.reference.app.domain.calls.isDial
import com.sinch.rtc.vvc.reference.app.domain.user.User
import com.sinch.rtc.vvc.reference.app.domain.user.UserDao
import com.sinch.rtc.vvc.reference.app.features.calls.newcall.validator.AppDestinationValidator
import com.sinch.rtc.vvc.reference.app.features.calls.newcall.validator.ConferenceDestinationValidator
import com.sinch.rtc.vvc.reference.app.features.calls.newcall.validator.DestinationValidator
import com.sinch.rtc.vvc.reference.app.features.calls.newcall.validator.NonEmptyDestinationValidator
import com.sinch.rtc.vvc.reference.app.features.calls.newcall.validator.PSTNDestinationValidator
import com.sinch.rtc.vvc.reference.app.features.calls.newcall.validator.SipDestinationValidator
import com.sinch.rtc.vvc.reference.app.utils.mvvm.SingleLiveEvent
import java.util.Date

class NewCallViewModel(
    initialCallItem: CallItem?,
    app: Application,
    private val usedConfig: AppConfig,
    private val userDao: UserDao,
    private val callDao: CallDao
) : AndroidViewModel(app) {

    private val callItemMutable: MutableLiveData<CallItem> =
        MutableLiveData(
            initialCallItem ?: CallItem(
                CallType.AppToAppAudio,
                "",
                Date(),
                userId = loggedInUser?.id.orEmpty()
            )
        )

    private var destinationValidator: DestinationValidator =
        validatorFor(callItemMutable.value!!.type)

    private val loggedInUser: User? get() = userDao.loadLoggedInUser()

    val navigationEvents: SingleLiveEvent<NewCallNavigationEvent> = SingleLiveEvent()

    val callItem: LiveData<CallItem> get() = callItemMutable

    val dialOptionsError: LiveData<String?> =
        callItem.map { it.type.dialOptionsErrorOrNull(it.dialOptions) }

    val isProceedEnabled: LiveData<Boolean> = callItem.map {
        destinationValidator.isCalleeValid(it.destination) &&
            it.type.dialOptionsErrorOrNull(it.dialOptions) == null
    }

    val loggedInUserLiveData get() = userDao.getLoggedInUserLiveData()

    val callTypes: List<CallType>
        get() {
            val base = mutableListOf(
                CallType.AppToAppAudio,
                CallType.AppToAppVideo,
                CallType.AppToSip,
                CallType.AppToConference
            )
            return if (!usedConfig.cli.isNullOrBlank()) {
                base.apply { add(CallType.AppToPhone) }
            } else {
                base
            }
        }

    val dialTypes: List<CallType> get() = dialCallTypes

    private fun validatorFor(type: CallType): DestinationValidator = when (type) {
        CallType.AppToSip, CallType.DialToSip -> SipDestinationValidator()
        CallType.AppToPhone, CallType.DialToPhone -> PSTNDestinationValidator()
        CallType.AppToAppAudio, CallType.AppToAppVideo -> AppDestinationValidator()
        CallType.AppToConference -> ConferenceDestinationValidator()
        CallType.DialToVoiceRelay, CallType.DialToStream -> NonEmptyDestinationValidator()
    }

    fun onCallTypeSelected(newType: CallType) {
        if (newType == callItem.value?.type) return
        destinationValidator = validatorFor(newType)
        callItemMutable.value = callItem.value?.copy(
            type = newType,
            serviceId = callItem.value?.serviceId.takeIf { newType.isDial },
            // Every type names its options differently, so what was typed cannot be carried over.
            dialOptions = null
        )
    }

    fun onNewDestination(newDestination: String) {
        if (newDestination != callItem.value?.destination) {
            callItemMutable.value = callItem.value?.copy(destination = newDestination)
        }
    }

    fun onNewServiceId(newServiceId: String) {
        if (newServiceId != callItem.value?.serviceId) {
            callItemMutable.value = callItem.value?.copy(serviceId = newServiceId)
        }
    }

    fun onNewDialOptions(newDialOptions: String) {
        if (newDialOptions != callItem.value?.dialOptions) {
            callItemMutable.value = callItem.value?.copy(dialOptions = newDialOptions)
        }
    }

    fun onCallButtonClicked() {
        val newCallItem = callItem.value?.copy(startDate = Date(), itemId = 0) ?: return
        navigationEvents.postValue(OutgoingCall(callDao.insertAndGetWithGeneratedId(newCallItem)))
    }

}