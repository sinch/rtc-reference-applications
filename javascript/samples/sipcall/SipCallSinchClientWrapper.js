import OutboundAudioCallSinchClientWrapper from "../common/OutboundAudioCallSinchClientWrapper.js";
import SipCallUI from "./SipCallUI.js";

export default class SipCallSinchClientWrapper extends OutboundAudioCallSinchClientWrapper {
  constructor() {
    super(
      (callClient, destination) => callClient.callSip(destination),
      SipCallUI,
    );
  }
}
