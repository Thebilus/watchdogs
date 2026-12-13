/**
 * Catalog search (Strategy A, from scratch).
 *
 * Runs the existing resource data as a local search module, so the app can
 * query its own catalog without leaving the page.
 */

import { resources, SUBCATEGORIES } from "../data/resources.js";

/** @param {string} query */
export function searchCatalog(query) {
  const term = String(query || "").trim().toLowerCase();
  if (!term) return [];

  return resources.filter((entry) =>
    [entry.name, entry.author, entry.description, ...entry.tags, entry.type]
      .join(" ")
      .toLowerCase()
      .includes(term),
  );
}

const escape = (value) =>
  String(value).replace(/[&<>"']/g, (char) =>
    ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[char],
  );

const categoryLabel = (id) =>
  SUBCATEGORIES.find((item) => item.id === id)?.label || id;

export const catalogTool = {
  id: "catalog-search",
  name: "Catalog search",
  category: "osint-profiler",
  status: "integrated",
  capabilities: ["local search", "offline", "catalog data"],
  license: "Original work. Catalog metadata only.",
  note: "Searches the 12 catalog entries in this page.",
  isAvailable: () => true,
  healthCheck: () => ({ ok: true, detail: "Local module. No network." }),
  launch(input) {
    const query = typeof input === "string" ? input : input?.query;
    const matches = searchCatalog(query);
    return {
      status: "ok",
      summary: matches.length
        ? `${matches.length} match${matches.length === 1 ? "" : "es"} for "${String(query).trim()}".`
        : `No catalog entry matches "${String(query || "").trim()}".`,
      data: matches,
    };
  },
  render(container, { run }) {
    container.innerHTML = `
      <form class="tool-form" data-form>
        <label class="field">
          <span>Search the catalog</span>
          <input name="query" placeholder="camera, python, shodan" maxlength="64" autocomplete="off" />
        </label>
        <button class="btn btn--run" type="submit">Search</button>
      </form>
      <div class="tool-output" data-output hidden></div>`;

    const form = container.querySelector("[data-form]");
    const output = container.querySelector("[data-output]");

    form.addEventListener("submit", async (event) => {
      event.preventDefault();
      const query = new FormData(form).get("query");
      const result = await run({ query });
      output.hidden = false;
      output.innerHTML = renderResult(result);
    });
  },
};

function renderResult(result) {
  if (result.status !== "ok") {
    return `<p class="tool-error">${escape(result.error || "No result.")}</p>`;
  }
  if (!result.data.length) {
    return `<p class="tool-empty">${escape(result.summary)}</p>`;
  }

  return `
    <p class="tool-summary">${escape(result.summary)}</p>
    <ul class="tool-results">
      ${result.data
        .map(
          (entry) => `
        <li>
          <p class="tool-results__name">${escape(entry.name)}</p>
          <p class="tool-results__meta">${escape(entry.author)} // ${escape(categoryLabel(entry.subcategory))}</p>
          <p class="tool-results__text">${escape(entry.description)}</p>
        </li>`,
        )
        .join("")}
    </ul>`;
}
