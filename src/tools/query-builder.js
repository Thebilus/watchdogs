/**
 * Query builder (Strategy A, from scratch).
 *
 * Querytool is a Google Sheets framework and its repository moved to
 * osintshifu/querytool. It has no license, so no code or sheet is copied. This
 * module rebuilds only the public idea: turn structured fields into search
 * query strings. The queries stay on the user's machine and open in a new tab.
 */

const ENGINES = {
  google: { id: "google", label: "Google", url: "https://www.google.com/search?q=" },
  bing: { id: "bing", label: "Bing", url: "https://www.bing.com/search?q=" },
  duckduckgo: {
    id: "duckduckgo",
    label: "DuckDuckGo",
    url: "https://duckduckgo.com/?q=",
  },
};

export const SEARCH_ENGINES = Object.values(ENGINES);

const quote = (value) => (value.includes(" ") ? `"${value}"` : value);

/**
 * Build search strings from the fields the user filled in.
 * @param {{name?: string, username?: string, email?: string, location?: string, platform?: string}} fields
 * @returns {{label: string, query: string}[]}
 */
export function buildQueries(fields = {}) {
  const name = (fields.name || "").trim();
  const username = (fields.username || "").trim().replace(/^@/, "");
  const email = (fields.email || "").trim();
  const location = (fields.location || "").trim();
  const platform = (fields.platform || "").trim();

  const queries = [];

  if (name) {
    queries.push({ label: "Exact name", query: quote(name) });
    if (location) {
      queries.push({ label: "Name and place", query: `${quote(name)} ${quote(location)}` });
    }
  }
  if (username) {
    const handle = `"${username}"`;
    queries.push({
      label: "Handle",
      query: platform ? `${handle} site:${platform}` : handle,
    });
  }
  if (email) {
    queries.push({ label: "Email", query: `"${email}"` });
    queries.push({ label: "Email in documents", query: `"${email}" filetype:pdf` });
  }
  if (name && email) {
    queries.push({ label: "Name and email", query: `${quote(name)} "${email}"` });
  }
  if (platform && (name || username)) {
    queries.push({
      label: "Profile on platform",
      query: `${quote(name || username)} site:${platform}`,
    });
  }

  return queries;
}

export function engineUrl(engineId, query) {
  const engine = ENGINES[engineId] || ENGINES.google;
  return engine.url + encodeURIComponent(query);
}

const escape = (value) =>
  String(value).replace(/[&<>"']/g, (char) =>
    ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[char],
  );

export const queryBuilderTool = {
  id: "query-builder",
  name: "Query builder",
  category: "people-search",
  status: "integrated",
  capabilities: ["query strings", "offline", "no scraping"],
  license: "Original work. No third-party code.",
  note: "Builds search strings from fields you enter. It never visits the sites.",
  isAvailable: () => true,
  healthCheck: () => ({ ok: true, detail: "Local module. No network." }),
  launch(input) {
    const queries = buildQueries(input || {});
    if (!queries.length) {
      return {
        status: "error",
        error: "Fill at least one field to build a query.",
      };
    }
    return {
      status: "ok",
      summary: `${queries.length} quer${queries.length === 1 ? "y" : "ies"} built.`,
      data: queries,
    };
  },
  render(container, { run }) {
    container.innerHTML = `
      <form class="tool-form tool-form--grid" data-form>
        <label class="field"><span>Name</span>
          <input name="name" autocomplete="off" maxlength="64" />
        </label>
        <label class="field"><span>Username</span>
          <input name="username" autocomplete="off" maxlength="40" placeholder="@handle" />
        </label>
        <label class="field"><span>Email</span>
          <input name="email" type="email" autocomplete="off" maxlength="80" />
        </label>
        <label class="field"><span>Location</span>
          <input name="location" autocomplete="off" maxlength="64" />
        </label>
        <label class="field"><span>Platform</span>
          <input name="platform" autocomplete="off" maxlength="40" placeholder="github.com" />
        </label>
        <label class="field"><span>Search engine</span>
          <select name="engine">
            ${SEARCH_ENGINES.map(
              (engine) => `<option value="${engine.id}">${engine.label}</option>`,
            ).join("")}
          </select>
        </label>
        <button class="btn btn--run" type="submit">Build queries</button>
      </form>
      <p class="tool-hint">Only lawful, authorized research. No automated requests are made.</p>
      <div class="tool-output" data-output hidden></div>`;

    const form = container.querySelector("[data-form]");
    const output = container.querySelector("[data-output]");

    form.addEventListener("submit", async (event) => {
      event.preventDefault();
      const data = Object.fromEntries(new FormData(form).entries());
      const result = await run(data);
      output.hidden = false;

      if (result.status !== "ok") {
        output.innerHTML = `<p class="tool-error">${escape(result.error || "No result.")}</p>`;
        return;
      }

      output.innerHTML = `
        <p class="tool-summary">${escape(result.summary)}</p>
        <ul class="query-list">
          ${result.data
            .map(
              (item) => `
            <li>
              <p class="query-list__label">${escape(item.label)}</p>
              <code class="query-list__code">${escape(item.query)}</code>
              <a class="open" href="${escape(engineUrl(data.engine, item.query))}"
                 target="_blank" rel="noopener noreferrer">
                Search <span aria-hidden="true">↗</span>
              </a>
            </li>`,
            )
            .join("")}
        </ul>`;
    });
  },
};
