import OutboundAudioCallUI from "../common/OutboundAudioCallUI.js";
import {
  initEchoButton,
  enableEcho,
  resetEcho,
  initRemoteEchoButton,
  enableRemoteEcho,
  resetRemoteEcho,
  isRemoteEchoActive,
} from "../common/common.js";

export default class SipCallUI extends OutboundAudioCallUI {
  constructor(sinchPhone) {
    super(sinchPhone);
    initEchoButton();
    initRemoteEchoButton();
  }

  onCallEstablished(call) {
    super.onCallEstablished(call);
    enableEcho(call);
    enableRemoteEcho(call, this.audio);
  }

  onCallEnded(call) {
    super.onCallEnded(call);
    resetEcho();
    resetRemoteEcho();
  }

  onCallQualityWarningEvent(call, callQualityWarningEvent) {
    if (
      isRemoteEchoActive() &&
      callQualityWarningEvent.name === "zeroInboundAudioLevel"
    ) {
      return; // expected while app-side remote audio processing is active
    }
    super.onCallQualityWarningEvent(call, callQualityWarningEvent);
  }
}
