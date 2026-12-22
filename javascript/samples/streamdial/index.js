import {
  getDialOptions,
  renderOutboundAudioDialPage,
} from "../common/DialPage.js";
import OutboundAudioCallSinchClientWrapper from "../common/OutboundAudioCallSinchClientWrapper.js";

renderOutboundAudioDialPage({
  title: "In-app to Stream dial demo (Voice v2)",
  description:
    "Enter a Stream endpoint URL and optionally provide Voice v2 dial options.",
  destinationPlaceholder: "Enter Stream URL, for example wss://example.com",
  parametersPlaceholder:
    'Parameters (JSON), for example {"streamOptions":{"codec":"pcm","sampleRate":8000,"version":1},"callHeaders":[{"key":"X-Custom","value":"a"}]}',
  icon: "podcasts",
});

const wrapper = new OutboundAudioCallSinchClientWrapper(
  (callClient, destination) =>
    callClient.dialStream(destination, getDialOptions()),
);
wrapper.start();
