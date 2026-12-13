/**
 * Shodan client (Strategy C, from scratch).
 *
 * A thin client for the official Shodan API. The key is entered by the user
 * and kept in this browser only. No key is shipped with the app.
 *
 * Note: the module has not been run with a real key here, so browser CORS
 * access to api.shodan.io is not confirmed. If the browser blocks the call, the
 * module reports the error and stays in "Needs config".
 */

export const SHODAN_KEY_STORAGE = "wd.shodan-key";
export const SHODAN_MIN_INTERVAL_MS = 1100;

let lastCallAt = 0;

export function readKey(storage = null) {
  if (!storage) return "";
  try {
    return storage.getItem(SHODAN_KEY_STORAGE) || "";
  } catch {
    return "";
  }
}

export function saveKey(storage, key) {
  if (!storage) return false;
  try {
    if (key) storage.setItem(SHODAN_KEY_STORAGE, key);
    else storage.removeItem(SHODAN_KEY_STORAGE);
    return true;
  } catch {
    return false;
  }
}

/**
 * Search Shodan hosts.
 * @param {{ query: string, key: string, fetchImpl?: Function, now?: number, timeoutMs?: number }} options
 */
export async function searchHosts({
  query,
  key,
  fetchImpl = globalThis.fetch,
  now = Date.now(),
  timeoutMs = 12000,
}) {
  const term = String(query || "").trim();
  if (!term) throw new Error("Enter a Shodan search query.");
  if (!key) throw new Error("Add your Shodan API key first.");

  if (now - lastCallAt < SHODAN_MIN_INTERVAL_MS) {
    throw new Error("Rate limit: wait about one second between searches.");
  }
  lastCallAt = now;

  const url = new URL("https://api.shodan.io/shodan/host/search");
  url.searchParams.set("key", key);
  url.searchParams.set("query", term);

  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);

  let response;
  try {
    response = await fetchImpl(url.toString(), { signal: controller.signal });
  } finally {
    clearTimeout(timer);
  }

  if (response.status === 401) throw new Error("The Shodan key was rejected.");
  if (response.status === 429) throw new Error("Shodan rate limit. Try again later.");
  if (!response.ok) throw new Error(`Shodan returned HTTP ${response.status}.`);

  const body = await response.json();
  const matches = Array.isArray(body.matches) ? body.matches : [];

  return {
    total: body.total || 0,
    matches: matches.slice(0, 10).map((match) => ({
      ip: match.ip_str || "",
      port: match.port || "",
      org: match.org || "",
      product: match.product || "",
      country: match.location?.country_name || "",
    })),
  };
}

const escape = (value) =>
  String(value).replace(/[&<>"']/g, (char) =>
    ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[char],
  );

export function createShodanTool(storage) {
  const available = () => readKey(storage).length > 0;

  return {
    id: "shodan",
    name: "Shodan client",
    category: "camera-access",
    status: "needs-config",
    capabilities: ["official API", "rate limited", "key in browser only"],
    license: "Original work. Shodan API terms apply.",
    externalUrl: "https://developer.shodan.io",
    note: "Needs a Shodan API key. The key stays in this browser.",
    configHint: "Open the module and save your Shodan API key. Docs: developer.shodan.io.",
    isAvailable: available,
    healthCheck: () =>
      available()
        ? { ok: true, detail: "Key saved. Network calls not checked." }
        : { ok: false, detail: "No API key saved." },
    async launch(input) {
      const key = readKey(storage);
      const query = typeof input === "string" ? input : input?.query;
      if (!key) throw new Error("Add your Shodan API key first.");
      const result = await searchHosts({ query, key });
      return {
        status: "ok",
        summary: `${result.total} hosts match "${String(query).trim()}".`,
        data: result,
      };
    },
    render(container, { run }) {
      container.innerHTML = `
        <form class="tool-form" data-form>
          <label class="field">
            <span>Shodan API key (stored in this browser only)</span>
            <input name="key" type="password" autocomplete="off" spellcheck="false" value="${escape(readKey(storage))}" />
          </label>
          <label class="field">
            <span>Query</span>
            <input name="query" placeholder='product:"Hikvision" country:US' maxlength="120" autocomplete="off" />
          </label>
          <button class="btn btn--run" type="submit">Search hosts</button>
        </form>
        <p class="tool-hint">
          Rate limit: one search about every second. Respect the Shodan terms of service.
          No key is committed to this repo.
        </p>
        <div class="tool-output" data-output hidden></div>`;

      const form = container.querySelector("[data-form]");
      const output = container.querySelector("[data-output]");
      const keyField = form.elements.key;

      keyField.addEventListener("change", () => {
        saveKey(storage, keyField.value.trim());
      });

      form.addEventListener("submit", async (event) => {
        event.preventDefault();
        saveKey(storage, keyField.value.trim());
        const result = await run({ query: form.elements.query.value });
        output.hidden = false;

        if (result.status !== "ok") {
          output.innerHTML = `<p class="tool-error">${escape(result.error || "No result.")}</p>`;
          return;
        }

        output.innerHTML = `
          <p class="tool-summary">${escape(result.summary)}</p>
          <ul class="tool-results">
            ${result.data.matches
              .map(
                (match) => `
              <li>
                <p class="tool-results__name">${escape(match.ip)}:${escape(match.port)}</p>
                <p class="tool-results__meta">${escape(match.org)} ${escape(match.country)}</p>
                <p class="tool-results__text">${escape(match.product || "No product banner")}</p>
              </li>`,
              )
              .join("") || '<li class="tool-empty">No matches.</li>'}
          </ul>`;
      });
    },
  };
}
