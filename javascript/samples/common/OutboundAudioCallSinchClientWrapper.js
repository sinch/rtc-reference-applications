import {
  getJwtToken,
  getUserId,
  getApplicationKey,
  setText,
  getEnvironmentHost,
  showNotification,
} from "./common.js";
import OutboundAudioCallUI from "./OutboundAudioCallUI.js";

export default class OutboundAudioCallSinchClientWrapper {
  constructor(startCall, UIClass = OutboundAudioCallUI) {
    this.startCall = startCall;
    this.sinchClient = Sinch.getSinchClientBuilder()
      .applicationKey(getApplicationKey())
      .userId(getUserId())
      .environmentHost(getEnvironmentHost())
      .build();

    this.sinchClient.addListener(this.#sinchClientListener());
    this.ui = new UIClass(this);
  }

  start() {
    this.sinchClient.start();
    this.ui.start();
  }

  #sinchClientListener() {
    return {
      onClientStarted: () => {
        this.ui.getInput("to", "call", async (destination) => {
          try {
            const trimmedDestination = destination.trim();
            if (!trimmedDestination) {
              throw new Error("Destination is required.");
            }
            setText("call", "Hangup");
            const call = await this.startCall(
              this.sinchClient.callClient,
              trimmedDestination,
            );
            this.#outboundCall(call);
          } catch (error) {
            setText("call", "Call");
            showNotification({ message: error.message, isSuccess: false });
            console.error(error);
          }
        });
      },

      onCredentialsRequired: (sinchClient, clientRegistration) => {
        getJwtToken()
          .then(clientRegistration.register)
          .catch((error) => {
            clientRegistration.registerFailed();
            console.error(error);
          });
      },

      onClientFailed: (sinchClient, error) => {
        console.error(error);
      },
    };
  }

  #outboundCall(currentCall) {
    this.ui.setCurrentCall(currentCall);
    currentCall.addListener({
      onCallProgressing: (call) => {
        this.ui.onCallProgressing(call);
      },
      onCallRinging: (call) => {
        this.ui.onCallRinging(call);
      },
      onCallAnswered: (call) => {
        this.ui.onCallAnswered(call);
      },
      onCallEstablished: (call) => {
        this.ui.onCallEstablished(call);
      },
      onCallEnded: (call) => {
        this.ui.onCallEnded(call);
      },
      onCallQualityWarningEvent: (call, callQualityWarningEvent) => {
        this.ui.onCallQualityWarningEvent(call, callQualityWarningEvent);
      },
    });
  }
}
