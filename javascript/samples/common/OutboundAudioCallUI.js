import {
  OUTGOING_RINGTONE,
  ringtone,
  setText,
  showCallQualityWarningEventNotification,
  initDeviceSelectors,
  setMediaSource,
  setAudioOutput,
  initMuteButton,
  enableMute,
  resetMute,
} from "./common.js";

export default class OutboundAudioCallUI {
  constructor(sinchPhone) {
    this.sinchPhone = sinchPhone;
    this.audio = new Audio();
    this.handleDeviceSelectors();
    initMuteButton();
    setText("version", `Sinch - Version:  ${Sinch.version}`);
  }

  start() {
    this.setStatus("Sinch client is started");
  }

  onCallProgressing(call) {
    this.setStatus(`Call progressing ${call.remoteUserId}`);
    this.ringToneAudio = ringtone(OUTGOING_RINGTONE);
    this.ringToneAudio.play().catch(() => undefined);
  }

  onCallRinging(call) {
    this.setStatus(`Call ringing ${call.remoteUserId}`);
    if (call.isEarlyMedia) {
      console.log(`Early media available for call ${call.id}`);
      this.ringToneAudio?.pause();
      this.playAudio(call);
    }
  }

  onCallAnswered(call) {
    this.setStatus(
      `Call answered ${call.remoteUserId}. Establishing connection...`,
    );
    this.ringToneAudio?.pause();
  }

  onCallEstablished(call) {
    this.playAudio(call);
    this.setStatus(`Call established with ${call.remoteUserId}`);
    enableMute(call);
  }

  onCallEnded(call) {
    this.setStatus(`Call ended ${call.remoteUserId}`);
    setText("call", "Call");
    this.ringToneAudio?.pause();
    resetMute();
    this.resetCurrentCall();
  }

  onCallQualityWarningEvent(_call, callQualityWarningEvent) {
    showCallQualityWarningEventNotification(callQualityWarningEvent);
  }

  getInput(field, button, resolve) {
    document.getElementById(button).addEventListener("click", (event) => {
      event.preventDefault();
      if (this.currentCall) {
        this.currentCall.hangup();
      } else {
        resolve(document.getElementById(field).value);
      }
    });
  }

  resetCurrentCall() {
    this.currentCall = null;
  }

  setCurrentCall(call) {
    this.currentCall = call;
  }

  playAudio(call) {
    this.audio.autoplay = true;
    this.audio.srcObject = call.incomingStream;
  }

  setStatus(text) {
    setText("statusheader", text);
    console.log(text);
  }

  handleDeviceSelectors() {
    initDeviceSelectors();
    document
      .getElementById("audioSource")
      .addEventListener("change", () =>
        setMediaSource(this.sinchPhone.sinchClient, false),
      );
    document
      .getElementById("audioOutput")
      .addEventListener("change", () => setAudioOutput(this.audio));
    navigator.mediaDevices.ondevicechange = initDeviceSelectors;
  }
}
