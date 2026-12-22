const pageChrome = (content) => `
  <div class="decorative-stars">
    <div class="star star1">&#10022;</div>
    <div class="star star2">&#10022;</div>
    <div class="star star3">&#10022;</div>
    <div class="star star4">&#10022;</div>
    <div class="star star5">&#10022;</div>
    <div class="star star6">&#10022;</div>
  </div>
  <div class="container">
    <div class="browser-window">
      <div class="browser-dot dot-red"></div>
      <div class="browser-dot dot-yellow"></div>
      <div class="browser-dot dot-green"></div>
    </div>
    <div class="browser-content">
      <div class="logo-section">
        <a href="../index.html">
          <img
            src="../common/style/sinch_logomark_black.png"
            class="logo-icon"
            alt="Sinch"
          />
        </a>
      </div>
      ${content}
    </div>
  </div>
  <div id="notification-container" class="notification-container"></div>
  <footer class="footer">
    <div id="version"></div>
    <span>&copy; Powered by Sinch <span id="year"></span></span>
  </footer>
`;

const instructions = (title, description, icon) => `
  <ul class="collapsible">
    <li>
      <div class="collapsible-header">
        <i class="material-icons">menu</i>
        <span class="header_l1">${title}</span>
      </div>
      <div class="collapsible-body">
        <ul class="collection">
          <li class="collection-item avatar">
            <i class="small material-icons circle green">${icon}</i>
            <span class="header_l1">Make a dial</span>
            <p>${description}</p>
          </li>
        </ul>
      </div>
    </li>
  </ul>
`;

const audioSelectors = () => `
  <div class="input-field">
    <select id="audioSource">
      <option value="" disabled selected>Select audio source</option>
    </select>
  </div>
  <div class="input-field">
    <select id="audioOutput">
      <option value="" disabled selected>Select audio output</option>
    </select>
  </div>
`;

const serviceIdInput = () => `
  <div class="input-field">
    <i class="material-icons prefix">badge</i>
    <input
      placeholder="Optional Service ID (Voice v2)"
      id="serviceId"
      type="text"
    />
  </div>
`;

const parametersInput = (placeholder) => `
  <div class="input-field">
    <i class="material-icons prefix">data_object</i>
    <input
      placeholder='${placeholder}'
      id="parameters"
      type="text"
    />
  </div>
`;

const initializePage = () => {
  window.M.FormSelect.init(document.querySelectorAll("select"));
  document.querySelectorAll(".collapsible-header").forEach((header) => {
    header.addEventListener("click", (event) => {
      event.preventDefault();
      const collapsible = header.closest(".collapsible");
      collapsible.classList.toggle("active");
      header.closest("li")?.classList.toggle("active");
    });
  });
  const stars = document.querySelectorAll(".star");
  for (let index = 0; index < stars.length; index += 1) {
    const star = stars[index];
    star.style.animation = `float ${3 + index * 0.5}s ease-in-out infinite`;
    star.style.animationDelay = `${index * 0.2}s`;
  }
  document.getElementById("year").textContent = new Date().getFullYear();
};

const parseCallHeaders = (callHeaders) => {
  if (callHeaders === undefined || callHeaders === null) {
    return undefined;
  }
  if (Array.isArray(callHeaders)) {
    return callHeaders.map((header) => {
      if (
        header === null ||
        typeof header !== "object" ||
        typeof header.key !== "string" ||
        typeof header.value !== "string"
      ) {
        throw new Error(
          'Each callHeaders entry needs string "key" and "value".',
        );
      }
      return { key: header.key, value: header.value };
    });
  }
  if (typeof callHeaders === "object") {
    return Object.entries(callHeaders).map(([key, value]) => {
      if (typeof value !== "string") {
        throw new Error(`callHeaders value for "${key}" must be a string.`);
      }
      return { key, value };
    });
  }
  throw new Error(
    "callHeaders must be an object or an array of key/value objects.",
  );
};

export const getDialOptions = () => {
  const parametersValue = document.getElementById("parameters")?.value.trim();
  let options = {};

  if (parametersValue) {
    try {
      options = JSON.parse(parametersValue);
    } catch (error) {
      throw new Error(`Invalid Parameters JSON: ${error.message}`);
    }

    if (
      options === null ||
      Array.isArray(options) ||
      typeof options !== "object"
    ) {
      throw new Error("Parameters must be a JSON object.");
    }

    const callHeaders = parseCallHeaders(options.callHeaders);
    if (callHeaders !== undefined) {
      options = { ...options, callHeaders };
    }
  }

  const serviceId = document.getElementById("serviceId")?.value.trim();
  return serviceId ? { ...options, serviceId } : options;
};

export const renderOutboundAudioDialPage = ({
  title,
  description,
  destinationPlaceholder,
  parametersPlaceholder,
  icon,
}) => {
  document.body.innerHTML = pageChrome(`
    ${instructions(title, description, icon)}
    <div id="status" class="status">
      <span id="statusheader">Sinch client is not started</span>
    </div>
    <section>
      <form>
        ${audioSelectors()}
        <div class="input-box">
          <fieldset>
            <div class="input-field">
              <i class="material-icons prefix">${icon}</i>
              <input
                placeholder="${destinationPlaceholder}"
                id="to"
                type="text"
              />
            </div>
            ${serviceIdInput()}
            ${parametersInput(parametersPlaceholder)}
          </fieldset>
          <div class="button-group">
            <button class="btn-small" type="button" id="call">Call</button>
            <button class="btn-small" type="button" disabled id="mute">
              Mute
            </button>
          </div>
        </div>
      </form>
    </section>
  `);
  initializePage();
};
