@file:OptIn(SinchBetaApi::class)

package com.sinch.rtc.vvc.reference.app.domain.calls

import android.content.Context
import com.sinch.android.rtc.SinchBetaApi
import com.sinch.android.rtc.calling.DialPhoneNumberOptions
import com.sinch.android.rtc.calling.DialSipOptions
import com.sinch.android.rtc.calling.DialStreamOptions
import com.sinch.android.rtc.calling.DialVoiceRelayOptions
import com.sinch.gson.Gson
import com.sinch.gson.JsonArray
import com.sinch.gson.JsonElement
import com.sinch.gson.JsonObject
import com.sinch.gson.JsonParser
import com.sinch.gson.JsonSyntaxException
import com.sinch.rtc.vvc.reference.app.R

private const val CALL_HEADERS_KEY = "callHeaders"
private const val HEADER_KEY = "key"
private const val HEADER_VALUE = "value"

val CallType.dialOptionsClass: Class<*>?
    get() = when (this) {
        CallType.DialToPhone -> DialPhoneNumberOptions::class.java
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
    val options = root.asJsonObject
    options.entrySet().map { it.key }.firstOrNull { it !in dialOptionNames }
        ?.let { unknown ->
            throw JsonSyntaxException("unknown option \"$unknown\", expected any of $dialOptionNames")
        }
    options.get(CALL_HEADERS_KEY)?.let { options.add(CALL_HEADERS_KEY, normalizedCallHeaders(it)) }
    return Gson().fromJson(options, optionsClass)
}

private fun normalizedCallHeaders(callHeaders: JsonElement): JsonElement = when {
    callHeaders.isJsonNull -> callHeaders
    callHeaders.isJsonArray -> callHeaders.asJsonArray.onEach { entry ->
        val header = entry.takeIf { it.isJsonObject }?.asJsonObject
        if (header == null || header.size() != 2 ||
            !header.get(HEADER_KEY).isJsonString || !header.get(HEADER_VALUE).isJsonString
        ) {
            throw JsonSyntaxException("each callHeaders entry needs string \"$HEADER_KEY\" and \"$HEADER_VALUE\"")
        }
    }
    callHeaders.isJsonObject -> JsonArray().apply {
        callHeaders.asJsonObject.entrySet().forEach { (key, value) ->
            if (!value.isJsonString) {
                throw JsonSyntaxException("callHeaders value for \"$key\" must be a string")
            }
            add(JsonObject().apply {
                addProperty(HEADER_KEY, key)
                addProperty(HEADER_VALUE, value.asString)
            })
        }
    }
    else -> throw JsonSyntaxException("callHeaders must be an object or an array of key/value objects")
}

private val JsonElement?.isJsonString: Boolean
    get() = this != null && isJsonPrimitive && asJsonPrimitive.isString

fun CallType.dialOptionsErrorOrNull(json: String?): String? =
    try {
        parseDialOptions(json)
        null
    } catch (e: JsonSyntaxException) {
        (e.cause?.message ?: e.message).orEmpty().substringBefore('\n')
    }

fun CallType.dialOptionsExample(context: Context): String? = when (this) {
    CallType.DialToPhone -> context.getString(R.string.dial_options_example_phone)
    CallType.DialToSip -> context.getString(R.string.dial_options_example_sip)
    CallType.DialToVoiceRelay -> context.getString(R.string.dial_options_example_voice_relay)
    CallType.DialToStream -> context.getString(R.string.dial_options_example_stream)
    else -> null
}
