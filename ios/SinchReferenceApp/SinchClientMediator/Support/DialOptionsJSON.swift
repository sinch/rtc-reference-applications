import Foundation
import SinchRTC

/// Recognized keys: `cli`, `transport` ("udp"/"tcp"/"tls"), `callHeaders` (object),
/// `streamOptions` (object with `codec`/`sampleRate`/`version`), `enableInterruptions`, `ttsVoice`, `sttLanguage`.
/// All are optional except `ttsVoice` and `sttLanguage`, which a Voice Relay dial requires.
enum DialOptionsJSON {

  static func parse(_ text: String) throws -> [String: Any] {
    guard !text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty,
          let data = text.data(using: .utf8) else {
      return [:]
    }

    let json: Any
    do {
      json = try JSONSerialization.jsonObject(with: data)
    } catch {
      let reason = (error as NSError).userInfo[NSDebugDescriptionErrorKey] as? String ?? error.localizedDescription
      throw CallError.invalidDialOptionsJSON(reason)
    }

    guard let object = json as? [String: Any] else {
      throw CallError.invalidDialOptionsJSON("Top-level value must be a JSON object.")
    }

    return object
  }

  static func phoneNumberOptions(json: [String: Any], serviceId: String) -> SinchDialPhoneNumberOptions {
    return SinchDialPhoneNumberOptions(serviceId: resolvedServiceId(serviceId, json: json),
                                       cli: json["cli"] as? String)
  }

  static func sipOptions(json: [String: Any], serviceId: String) -> SinchDialSipOptions {
    return SinchDialSipOptions(serviceId: resolvedServiceId(serviceId, json: json),
                               transport: transport(json: json),
                               callHeaders: json["callHeaders"] as? [String: Any])
  }

  static func streamOptions(json: [String: Any], serviceId: String) -> SinchDialStreamOptions {
    return SinchDialStreamOptions(serviceId: resolvedServiceId(serviceId, json: json),
                                  streamOptions: streamConfiguration(json: json),
                                  callHeaders: json["callHeaders"] as? [String: Any])
  }

  static func voiceRelayOptions(json: [String: Any], serviceId: String) -> SinchDialVoiceRelayOptions {
    return SinchDialVoiceRelayOptions(ttsVoice: json["ttsVoice"] as? String ?? "Emma",
                                      sttLanguage: json["sttLanguage"] as? String ?? "en-GB",
                                      serviceId: resolvedServiceId(serviceId, json: json),
                                      enableInterruptions: json["enableInterruptions"] as? Bool,
                                      callHeaders: json["callHeaders"] as? [String: Any])
  }

  /// Falls back to a `serviceId` key in the JSON when the dedicated field is empty.
  private static func resolvedServiceId(_ serviceId: String, json: [String: Any]) -> String? {
    return serviceId.isEmpty ? json["serviceId"] as? String : serviceId
  }

  private static func transport(json: [String: Any]) -> SinchDialSipOptions.Transport? {
    switch (json["transport"] as? String)?.lowercased() {
      case "udp": return .udp
      case "tcp": return .tcp
      case "tls": return .tls
      default: return nil
    }
  }

  private static func streamConfiguration(json: [String: Any]) -> SinchDialStreamConfiguration? {
    guard let streamOptionsJSON = json["streamOptions"] as? [String: Any] else { return nil }

    return SinchDialStreamConfiguration(codec: streamOptionsJSON["codec"] as? String,
                                        sampleRate: streamOptionsJSON["sampleRate"] as? Int,
                                        version: streamOptionsJSON["version"] as? Int)
  }
}
