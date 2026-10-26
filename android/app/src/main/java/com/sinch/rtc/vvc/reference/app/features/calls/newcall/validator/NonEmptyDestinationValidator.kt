package com.sinch.rtc.vvc.reference.app.features.calls.newcall.validator

class NonEmptyDestinationValidator : DestinationValidator {

    override fun isCalleeValid(value: String): Boolean = value.isNotBlank()

}
