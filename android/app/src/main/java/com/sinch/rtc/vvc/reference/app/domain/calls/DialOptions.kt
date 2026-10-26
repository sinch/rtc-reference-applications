@file:OptIn(SinchBetaApi::class)

package com.sinch.rtc.vvc.reference.app.domain.calls

import android.content.Context
import com.sinch.android.rtc.SinchBetaApi
import com.sinch.android.rtc.calling.DialSipOptions
import com.sinch.android.rtc.calling.DialStreamOptions
import com.sinch.android.rtc.calling.DialVoiceRelayOptions
import com.sinch.gson.Gson
import com.sinch.gson.JsonParser
import com.sinch.gson.JsonSyntaxException
import com.sinch.rtc.vvc.reference.app.R

/** Options class of a dial type, null if it has none (Dial-to-Phone only takes a service id). */
val CallType.dialOptionsClass: Class<*>?
    get() = when (this) {
        CallType.DialToSip -> DialSipOptions::class.java
        CallType.DialToVoiceRelay -> DialVoiceRelayOptions::class.java
        CallType.DialToStream -> DialStreamOptions::class.java
        else -> null
    }

val CallType.hasDialOptions: Boolean get() = dialOptionsClass != null

val CallType.dialOptionNames: List<String>
    get() = dialOptionsClass?.declaredFields?.filterNot { it.isSynthetic }?.map { it.name }.orEmpty()

/**
 * Throws [JsonSyntaxException] when [json] is malformed or names an option this type does not have,
 * so a misspelled key is reported instead of silently dropped by Gson.
 */
fun CallType.parseDialOptions(json: String?): Any? {
    val optionsClass = dialOptionsClass ?: return null
    val trimmed = json?.trim().orEmpty()
    if (trimmed.isEmpty()) {
        return null
    }
    val root = JsonParser().parse(trimmed)
    if (!root.isJsonObject) {
        throw JsonSyntaxException("expected a JSON object")
    }
    root.asJsonObject.entrySet().map { it.key }.firstOrNull { it !in dialOptionNames }
        ?.let { unknown ->
            throw JsonSyntaxException("unknown option \"$unknown\", expected any of $dialOptionNames")
        }
    return Gson().fromJson(root, optionsClass)
}

fun CallType.dialOptionsErrorOrNull(json: String?): String? =
    try {
        parseDialOptions(json)
        null
    } catch (e: JsonSyntaxException) {
        (e.cause?.message ?: e.message).orEmpty().substringBefore('\n')
    }

fun CallType.dialOptionsExample(context: Context): String? = when (this) {
    CallType.DialToSip -> context.getString(R.string.dial_options_example_sip)
    CallType.DialToVoiceRelay -> context.getString(R.string.dial_options_example_voice_relay)
    CallType.DialToStream -> context.getString(R.string.dial_options_example_stream)
    else -> null
}
