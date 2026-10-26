import NumberCallSinchClientWrapper from "../numbercall/NumberCallSinchClientWrapper.js";
import { getDialOptions } from "../common/DialPage.js";

// Same UI and wrapper as numbercall, started with Voice v2 dialPhoneNumber.
new NumberCallSinchClientWrapper((callClient, destination) =>
  callClient.dialPhoneNumber(destination, getDialOptions()),
);
