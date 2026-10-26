import {
  OUTGOING_RINGTONE,
  ringtone,
  setState,
  setText,
  setVisibility,
  HIDE,
  SHOW,
  showCallQualityWarningEventNotification,
  initDeviceSelectors,
  setMediaSource,
  setAudioOutput,
  DISABLE,
  ENABLE,
  initMuteButton,
  enableMute,
  resetMute,
  initEchoButton,
  enableEcho,
  resetEcho,
  initRemoteEchoButton,
  enableRemoteEcho,
  resetRemoteEcho,
  isRemoteEchoActive,
} from "../common/common.js";

export default class NumberCallUI {
  constructor(sinchPhone) {
    this.sinchPhone = sinchPhone;
    this.audio = new Audio();
    this.setupDialerInput();
    this.handleStartClientClick(sinchPhone);
    this.handleDeviceSelectors();
    initMuteButton();
    initEchoButton();
    initRemoteEchoButton();
    setText("version", `Sinch - Version:  ${Sinch.version}`);
    setVisibility("sinchclient", SHOW);
    setVisibility("call-destination", HIDE);
    setState("audioSource", DISABLE);
    setState("audioOutput", DISABLE);
  }

  handleStartClientClick(sinchPhone) {
    document.getElementById("start-client").addEventListener("click", () => {
      sinchPhone.startSinchClient(this.getCallerIdentifier());
      setVisibility("sinchclient", HIDE);
      setVisibility("call-destination", SHOW);
      setVisibility("dialer", SHOW, "grid");
      setState("audioSource", ENABLE);
      setState("audioOutput", ENABLE);
      this.setStatus("Sinch client is started");
    });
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
    enableEcho(call);
    enableRemoteEcho(call, this.audio);
  }

  onCallEnded(call) {
    this.setStatus(`Call ended ${call.remoteUserId}`);
    setText("call", "Call");
    this.ringToneAudio?.pause();
    resetMute();
    resetEcho();
    resetRemoteEcho();
    this.resetCurrentCall();
  }

  onCallQualityWarningEvent(_call, callQualityWarningEvent) {
    if (
      isRemoteEchoActive() &&
      callQualityWarningEvent.name === "zeroInboundAudioLevel"
    ) {
      return; // expected while app-side remote audio processing is active
    }
    showCallQualityWarningEventNotification(callQualityWarningEvent);
  }

  playAudio(call) {
    this.audio.autoplay = true;
    this.audio.srcObject = call.incomingStream;
  }

  setupDialerInput() {
    const dialerInput = document.querySelectorAll(".btn-dialer");
    dialerInput.forEach((button) => {
      button.addEventListener("click", (event) => {
        const tone = event.target.innerHTML;
        const toValue = document.getElementById("to").value;
        const targetId = event.target.id;
        let newToValue = toValue + tone;
        if (targetId === "clear") {
          newToValue = toValue.slice(0, -1);
        }
        document.getElementById("to").value = newToValue;
        if (this.currentCall && targetId.startsWith("dtmf")) {
          console.log(`Placeholder for SendDTMF ==>${tone}`);
          new Audio(`../common/sounds/${event.target.id}.mp3`).play();
          this.currentCall.sendDtmf(tone);
        }
      });
    });
  }

  getInput(field, button, resolve) {
    document.getElementById(button).addEventListener("click", (e) => {
      e.preventDefault();
      if (this.currentCall) {
        this.currentCall.hangup();
      } else {
        resolve(document.getElementById(field).value);
      }
    });
  }

  getCallerIdentifier() {
    return document.getElementById("caller-identifier").value;
  }

  resetCurrentCall() {
    this.currentCall = null;
  }

  setCurrentCall(call) {
    this.currentCall = call;
  }

  setStatus(text) {
    setText("statusheader", text);
    console.log(text);
  }
}
