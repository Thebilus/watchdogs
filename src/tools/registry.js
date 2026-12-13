/**
 * Tool registry.
 *
 * Every audited repository is listed here, with its license, the audited
 * commit SHA and one integration status. See THIRD-PARTY-LICENSES.md for the
 * full audit table.
 */

import { catalogTool } from "./catalog-tool.js";
import { profilerTool } from "./profiler.js";
import { queryBuilderTool } from "./query-builder.js";
import { createShodanTool } from "./shodan.js";

const blocked = ({ id, name, category, capabilities, license, note, source }) => ({
  id,
  name,
  category,
  status: "blocked",
  capabilities,
  license,
  source,
  note,
  isAvailable: () => false,
  healthCheck: () => ({ ok: false, detail: note }),
  launch: async () => ({ status: "blocked", error: note }),
});

const external = ({ id, name, category, capabilities, license, note, externalUrl }) => ({
  id,
  name,
  category,
  status: "external",
  capabilities,
  license,
  note,
  externalUrl,
  isAvailable: () => true,
  healthCheck: () => ({ ok: true, detail: "Link only. No in-app module." }),
  launch: async () => ({ status: "external", url: externalUrl, summary: note }),
});

/**
 * @param {{ storage?: Storage | null }} [options]
 */
export function createTools({ storage = null } = {}) {
  return [
    profilerTool,
    catalogTool,
    queryBuilderTool,
    createShodanTool(storage),

    blocked({
      id: "fivem-ctos",
      name: "fivem-ctOS",
      category: "direct-ctos-replicas",
      capabilities: ["FiveM resource", "Lua"],
      license: "None (all rights reserved)",
      source: "https://github.com/XJMLN/fivem-ctOS @ 4d8ca9ceadbb",
      note: "No license and it needs a FiveM server. The profiler demo rebuilds the idea instead.",
    }),
    blocked({
      id: "ctos-zallaevan",
      name: "ctOS (zallaevan)",
      category: "direct-ctos-replicas",
      capabilities: ["UI replica"],
      license: "None (all rights reserved)",
      source: "https://github.com/zallaevan/ctOS @ a43362bd6cde",
      note: "No license file, so no code can be copied. UI reference only.",
    }),
    blocked({
      id: "blume-ctos",
      name: "blume-ctOS",
      category: "direct-ctos-replicas",
      capabilities: ["IoT security", "web"],
      license: "None (all rights reserved)",
      source: "https://github.com/0nsec/blume-ctOS @ e7d90ab81b05",
      note: "No license, and its scanners must not target networks you do not own.",
    }),
    blocked({
      id: "ctos-tsm-061",
      name: "ctOS (TSM-061)",
      category: "direct-ctos-replicas",
      capabilities: ["QML interface"],
      license: "GPL-3.0",
      source: "https://github.com/TSM-061/ctOS @ 06e67f79417e",
      note: "GPL-3.0. Copying it into this app would relicense the app, so it stays external.",
    }),
    external({
      id: "doctorfree-osint",
      name: "doctorfree/osint",
      category: "osint-profiler",
      capabilities: ["curated list", "MIT"],
      license: "MIT",
      note: "Curated list of tools. Not vendored; the catalog keeps its own entries.",
      externalUrl: "https://github.com/doctorfree/osint",
    }),
    external({
      id: "osint-framework",
      name: "OSINT Framework",
      category: "osint-profiler",
      capabilities: ["taxonomy", "MIT"],
      license: "MIT",
      note: "Large browsable tree. Not imported; the link opens in a new tab.",
      externalUrl: "https://osintframework.com",
    }),
    external({
      id: "insecam",
      name: "Insecam",
      category: "camera-access",
      capabilities: ["camera directory"],
      license: "No license. Site has no API.",
      note: "No in-app module. Automated access would break the site terms, so the app does not crawl it.",
      externalUrl: "https://www.insecam.org",
    }),
    blocked({
      id: "peoplescraper",
      name: "PeopleScraper",
      category: "people-search",
      capabilities: ["Python", "desktop GUI"],
      license: "None (all rights reserved)",
      source: "https://github.com/HelloByeLetsNot/PeopleScraper @ 7dba093f3666",
      note: "No license, and it is a Python desktop app. A static page cannot run it. Query builder covers the lawful part.",
    }),
    blocked({
      id: "fugitive",
      name: "Fugitive",
      category: "people-search",
      capabilities: ["Python", "profiling"],
      license: "None (all rights reserved)",
      source: "https://github.com/RetroPackets/Fugitive @ 5ecb711a117e",
      note: "No license and needs a Python runtime. Not integrated.",
    }),
  ];
}
