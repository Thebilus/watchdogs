/**
 * Tool adapter contract.
 *
 * Every in-app tool is a plain object that implements one interface:
 *
 *   {
 *     id, name, category, capabilities[], status,
 *     isAvailable(), launch(input), healthCheck(),
 *     license, source?, externalUrl?, note
 *   }
 *
 * Tools never touch app internals (filters, state, rendering). The hub calls the
 * adapter and renders the returned result. Every launch is written to an audit
 * log, as required for people-search and camera features.
 */

import { SUBCATEGORIES } from "../data/resources.js";

export const TOOL_STATUSES = [
  "integrated",
  "needs-config",
  "external",
  "blocked",
];

export const STATUS_LABELS = {
  integrated: "Integrated",
  "needs-config": "Needs config",
  external: "External only",
  blocked: "Blocked (license)",
};

export const STATUS_DESCRIPTIONS = {
  integrated: "Runs locally in this page.",
  "needs-config": "Works after you add the required key.",
  external: "No in-app module. Opens the source in a new tab.",
  blocked: "Not integrated. The reason is shown below.",
};

export const CATEGORY_IDS = SUBCATEGORIES.map((item) => item.id);

/**
 * Check one tool against the adapter contract.
 * @param {object} tool
 * @returns {string[]} Problems. An empty list means the tool is valid.
 */
export function validateTool(tool) {
  const problems = [];
  const label = (tool && (tool.id || tool.name)) || "unknown tool";

  if (!tool || typeof tool !== "object") return ["tool must be an object"];

  if (typeof tool.id !== "string" || !/^[a-z0-9-]+$/.test(tool.id)) {
    problems.push(`${label}: id must be a lowercase slug.`);
  }
  if (typeof tool.name !== "string" || tool.name.trim() === "") {
    problems.push(`${label}: name is required.`);
  }
  if (!CATEGORY_IDS.includes(tool.category)) {
    problems.push(`${label}: category "${tool.category}" is not a catalog subcategory.`);
  }
  if (!Array.isArray(tool.capabilities) || tool.capabilities.length === 0) {
    problems.push(`${label}: capabilities must be a non-empty array.`);
  }
  if (!TOOL_STATUSES.includes(tool.status)) {
    problems.push(`${label}: status "${tool.status}" is not a known status.`);
  }
  if (typeof tool.isAvailable !== "function") {
    problems.push(`${label}: isAvailable() is required.`);
  } else if (typeof tool.isAvailable() !== "boolean") {
    problems.push(`${label}: isAvailable() must return a boolean.`);
  }
  if (typeof tool.launch !== "function") {
    problems.push(`${label}: launch() is required.`);
  }
  if (typeof tool.healthCheck !== "function") {
    problems.push(`${label}: healthCheck() is required.`);
  } else {
    const health = tool.healthCheck();
    if (typeof health !== "object" || typeof health.ok !== "boolean") {
      problems.push(`${label}: healthCheck() must return { ok: boolean }.`);
    }
  }
  if (typeof tool.license !== "string" || tool.license.trim() === "") {
    problems.push(`${label}: license is required.`);
  }
  if (tool.status === "external") {
    if (typeof tool.externalUrl !== "string" || !/^https:\/\//.test(tool.externalUrl)) {
      problems.push(`${label}: external tools need an https externalUrl.`);
    }
  }
  if (tool.status === "blocked" && (typeof tool.note !== "string" || !tool.note.trim())) {
    problems.push(`${label}: blocked tools need a note with the reason.`);
  }
  if (["integrated", "needs-config"].includes(tool.status)) {
    if (typeof tool.render !== "function") {
      problems.push(`${label}: local tools need render() for their panel.`);
    }
  }

  return problems;
}

/** @param {object[]} tools */
export function validateTools(tools) {
  return tools.flatMap(validateTool);
}

const AUDIT_KEY = "wd.tool-audit";
const AUDIT_LIMIT = 60;

function readAudit(storage) {
  if (!storage) return [];
  try {
    const raw = storage.getItem(AUDIT_KEY);
    const parsed = raw ? JSON.parse(raw) : [];
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

/**
 * Small invocation log. It records the tool id, the outcome and the time.
 * Inputs are not stored, so no private search terms are kept.
 */
export function createAuditLog(storage = null) {
  let entries = readAudit(storage);

  return {
    record(toolId, outcome) {
      entries.push({ at: new Date().toISOString(), toolId, outcome });
      if (entries.length > AUDIT_LIMIT) entries = entries.slice(-AUDIT_LIMIT);
      if (!storage) return;
      try {
        storage.setItem(AUDIT_KEY, JSON.stringify(entries));
      } catch {
        /* Storage may be full or blocked. The log stays in memory. */
      }
    },
    list(limit = 8) {
      return entries.slice(-limit).reverse();
    },
    all() {
      return [...entries];
    },
    clear() {
      entries = [];
      if (!storage) return;
      try {
        storage.removeItem(AUDIT_KEY);
      } catch {
        /* Nothing to clear. */
      }
    },
  };
}

/**
 * Registry and launcher. It is the only route from the UI to a tool.
 * @param {object[]} tools
 * @param {{ audit?: ReturnType<typeof createAuditLog> }} [options]
 */
export function createToolRegistry(tools, { audit } = {}) {
  const registry = {
    tools,
    byId(id) {
      return tools.find((tool) => tool.id === id) || null;
    },
    byCategory(category) {
      return category === "all"
        ? [...tools]
        : tools.filter((tool) => tool.category === category);
    },
    statusOf(id) {
      const tool = registry.byId(id);
      if (!tool) return "blocked";
      if (tool.status === "blocked") return "blocked";
      if (tool.status === "external") return "external";
      return tool.isAvailable() ? "integrated" : "needs-config";
    },
    async launch(id, input) {
      const tool = registry.byId(id);
      if (!tool) {
        audit?.record(String(id), "unknown-tool");
        return { status: "error", error: "Unknown tool." };
      }
      if (tool.status === "blocked") {
        audit?.record(id, "blocked");
        return { status: "blocked", error: tool.note };
      }
      if (tool.status === "external") {
        audit?.record(id, "external");
        return { status: "external", url: tool.externalUrl, summary: tool.note || "" };
      }
      if (!tool.isAvailable()) {
        audit?.record(id, "needs-config");
        return {
          status: "needs-config",
          error: tool.configHint || "This tool needs a key before it can run.",
        };
      }

      try {
        const result = await tool.launch(input);
        audit?.record(id, result.status);
        return result;
      } catch (error) {
        audit?.record(id, "error");
        return {
          status: "error",
          error: error instanceof Error ? error.message : "The tool failed.",
        };
      }
    },
  };

  return registry;
}
