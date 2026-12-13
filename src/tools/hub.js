/**
 * Tools hub.
 *
 * Renders every registered tool, its integration status and a panel that runs
 * the local module. The hub only calls the adapter; it never touches catalog
 * state or filtering.
 */

import { SUBCATEGORIES } from "../data/resources.js";
import {
  STATUS_DESCRIPTIONS,
  STATUS_LABELS,
  createAuditLog,
  createToolRegistry,
} from "./adapter.js";
import { createTools } from "./registry.js";

const escape = (value) =>
  String(value).replace(/[&<>"']/g, (char) =>
    ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[char],
  );

function safeStorage() {
  try {
    const probe = "__wd__";
    window.localStorage.setItem(probe, "1");
    window.localStorage.removeItem(probe);
    return window.localStorage;
  } catch {
    return null;
  }
}

export function mountToolsHub() {
  const root = document.getElementById("tools-hub");
  if (!root) return null;

  const storage = safeStorage();
  const tools = createTools({ storage });
  const audit = createAuditLog(storage);
  const registry = createToolRegistry(tools, { audit });

  const nodes = {
    categories: document.getElementById("tool-categories"),
    grid: document.getElementById("tools-grid"),
    dialog: document.getElementById("tool-dialog"),
  };

  let activeCategory = "all";

  function statusOf(tool) {
    return registry.statusOf(tool.id);
  }

  function renderCategories() {
    const options = [
      { id: "all", label: "All tools" },
      ...SUBCATEGORIES.map((item) => ({ id: item.id, label: item.label })),
    ];

    nodes.categories.innerHTML = options
      .map((option) => {
        const count = registry.byCategory(option.id).length;
        return `
          <button class="chip" type="button" data-hub-category="${escape(option.id)}"
            aria-pressed="${activeCategory === option.id}">
            ${escape(option.label)}
            <span class="chip__count">${count}</span>
          </button>`;
      })
      .join("");
  }

  function renderGrid() {
    const list = registry.byCategory(activeCategory);
    nodes.grid.innerHTML = list
      .map((tool) => {
        const status = statusOf(tool);
        return `
          <li>
            <button class="tool-card" type="button" data-tool="${escape(tool.id)}">
              <span class="tool-card__row">
                <span class="micro-label">${escape(tool.id).toUpperCase()}</span>
                <span class="tool-status tool-status--${escape(status)}">${escape(
                  STATUS_LABELS[status],
                )}</span>
              </span>
              <span class="tool-card__name">${escape(tool.name)}</span>
              <span class="tool-card__note">${escape(tool.note || "")}</span>
              <span class="tool-card__caps">${tool.capabilities
                .map((cap) => `<span>${escape(cap)}</span>`)
                .join("")}</span>
            </button>
          </li>`;
      })
      .join("");
  }

  function openTool(id) {
    const tool = registry.byId(id);
    if (!tool) return;

    const status = statusOf(tool);
    const entries = audit.list(6);
    const isLocal = ["integrated", "needs-config"].includes(status);

    nodes.dialog.innerHTML = `
      <div class="tool-dialog__head">
        <div>
          <p class="micro-label">MODULE // ${escape(tool.id).toUpperCase()}</p>
          <h3 id="tool-dialog-title">${escape(tool.name)}</h3>
        </div>
        <button class="tool-dialog__close" type="button" data-close aria-label="Close panel">Close [ESC]</button>
      </div>
      <p class="tool-dialog__status tool-status tool-status--${escape(status)}">${escape(
        STATUS_LABELS[status],
      )}</p>
      <p class="tool-dialog__note">${escape(tool.note || STATUS_DESCRIPTIONS[status])}</p>
      <dl class="tool-dialog__meta">
        <div><dt>LICENSE</dt><dd>${escape(tool.license)}</dd></div>
        ${tool.source ? `<div><dt>SOURCE</dt><dd>${escape(tool.source)}</dd></div>` : ""}
      </dl>
      <div class="tool-dialog__body" data-body></div>
      ${
        status === "external"
          ? `<a class="btn btn--run" href="${escape(tool.externalUrl)}" target="_blank" rel="noopener noreferrer">Open source site ↗</a>`
          : ""
      }
      ${
        entries.length
          ? `<div class="tool-dialog__audit">
               <p class="micro-label">AUDIT LOG // THIS BROWSER</p>
               <ul>${entries
                 .map(
                   (entry) =>
                     `<li><code>${escape(entry.at.slice(11, 19))}</code> ${escape(entry.toolId)} → ${escape(entry.outcome)}</li>`,
                 )
                 .join("")}</ul>
             </div>`
          : ""
      }`;

    const body = nodes.dialog.querySelector("[data-body]");

    if (isLocal) {
      tool.render(body, {
        run: async (input) => {
          const result = await registry.launch(tool.id, input);
          const statusNow = statusOf(tool);
          const badge = nodes.dialog.querySelector(".tool-dialog__status");
          if (badge) {
            badge.className = `tool-dialog__status tool-status tool-status--${statusNow}`;
            badge.textContent = STATUS_LABELS[statusNow];
          }
          return result;
        },
      });
    } else {
      body.remove();
    }

    nodes.dialog.querySelector("[data-close]").addEventListener("click", () => {
      nodes.dialog.close();
    });

    if (!nodes.dialog.open) nodes.dialog.showModal();
    renderGrid();
  }

  nodes.categories.addEventListener("click", (event) => {
    const button = event.target.closest("[data-hub-category]");
    if (!button) return;
    activeCategory = button.dataset.hubCategory;
    renderCategories();
    renderGrid();
    document
      .querySelector(`[data-hub-category="${CSS.escape(activeCategory)}"]`)
      ?.focus();
  });

  nodes.grid.addEventListener("click", (event) => {
    const button = event.target.closest("[data-tool]");
    if (!button) return;
    openTool(button.dataset.tool);
  });

  renderCategories();
  renderGrid();

  return { registry, audit };
}
