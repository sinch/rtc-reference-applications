import {
  getDialOptions,
  renderOutboundAudioDialPage,
} from "../common/DialPage.js";
import OutboundAudioCallSinchClientWrapper from "../common/OutboundAudioCallSinchClientWrapper.js";

renderOutboundAudioDialPage({
  title: "In-app to SIP dial demo (Voice v2)",
  description:
    "Enter a SIP identity and optionally provide Voice v2 dial options.",
  destinationPlaceholder: "Enter SIP identity, for example user@example.com",
  parametersPlaceholder:
    'Parameters (JSON), for example {"transport":"tls","callHeaders":[{"key":"X-Custom","value":"a"},{"key":"X-Custom","value":"b"}]}',
  icon: "dialer_sip",
});

const wrapper = new OutboundAudioCallSinchClientWrapper(
  (callClient, destination) =>
    callClient.dialSip(destination, getDialOptions()),
);
wrapper.start();
