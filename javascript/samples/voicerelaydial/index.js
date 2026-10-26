import {
  getDialOptions,
  renderOutboundAudioDialPage,
} from "../common/DialPage.js";
import OutboundAudioCallSinchClientWrapper from "../common/OutboundAudioCallSinchClientWrapper.js";

renderOutboundAudioDialPage({
  title: "In-app to Voice Relay dial demo (Voice v2)",
  description:
    "Enter a Voice Relay server URL and optionally provide Voice v2 dial options.",
  destinationPlaceholder:
    "Enter Voice Relay URL, for example wss://example.com/agent",
  parametersPlaceholder:
    'Parameters (JSON), for example {"enableInterruptions":true,"ttsVoice":"Emma","sttLanguage":"en-US"}',
  icon: "settings_input_antenna",
});

const wrapper = new OutboundAudioCallSinchClientWrapper(
  (callClient, destination) =>
    callClient.dialVoiceRelay(destination, getDialOptions()),
);
wrapper.start();
