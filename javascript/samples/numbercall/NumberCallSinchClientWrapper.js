import {
  getJwtToken,
  getUserId,
  getApplicationKey,
  getEnvironmentHost,
  setText,
  showNotification,
} from "../common/common.js";
import NumberCallUI from "./NumberCallUI.js";

export default class NumberCallSinchClientWrapper {
  /**
   * @param startCall Optional `(callClient, destination) => call`;
   *   defaults to Voice v1 `callPhoneNumber`.
   */
  constructor(startCall) {
    this.startCall =
      startCall ??
      ((callClient, destination) => callClient.callPhoneNumber(destination));
    this.ui = new NumberCallUI(this);
  }

  startSinchClient(callerIdentifier) {
    this.sinchClient = Sinch.getSinchClientBuilder()
      .applicationKey(getApplicationKey())
      .userId(getUserId())
      .callerIdentifier(callerIdentifier)
      .environmentHost(getEnvironmentHost())
      .build();

    this.sinchClient.addListener(this.#sinchClientListener());
    this.sinchClient.start();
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
        console.log("Sinch - Start client failed");
        console.error(error);
      },
    };
  }

  #outboundCall(currentCall) {
    this.ui.setCurrentCall(currentCall);
    currentCall.addListener({
      // eslint-disable-next-line no-unused-vars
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
