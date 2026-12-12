/**
 * OSINT & ctOS Toolkit seed data.
 *
 * This file stores metadata only. The app never fetches, scrapes, proxies or
 * embeds the linked sites; every URL is an external link.
 */

export const PARENT_CATEGORY = {
  id: "osint-ctos-toolkit",
  label: "OSINT & ctOS Toolkit",
};

export const SUBCATEGORIES = [
  {
    id: "direct-ctos-replicas",
    label: "Direct ctOS Replicas",
    description: "Projects that recreate the ctOS interface or Profiler concept.",
  },
  {
    id: "osint-profiler",
    label: "OSINT Tools (Profiler Equivalent)",
    description: "General open-source intelligence collections and directories.",
  },
  {
    id: "camera-access",
    label: "Camera Access",
    description: "Search engines and directories for public camera feeds.",
  },
  {
    id: "people-search",
    label: "People Search",
    description: "Tools that gather public information about a person or subject.",
  },
];

export const RESOURCE_TYPES = [
  "repo",
  "web-service",
  "curated-list",
  "meta-resource",
  "placeholder",
];

export const RESOURCE_STATUSES = ["active", "archived", "needs-review"];

export const resources = [
  {
    id: "fivem-ctos",
    name: "fivem-ctOS",
    author: "XJMLN",
    subcategory: "direct-ctos-replicas",
    type: "repo",
    url: "https://github.com/XJMLN/fivem-ctOS",
    description:
      "FiveM Profiler resource inspired by Watch Dogs. Shows target details such as age, income and bank data.",
    tags: ["watch-dogs", "profiler", "fivem", "game-mod"],
    status: "active",
    lastVerified: "2026-12-12",
    notes: "Seeded from the curated list. Repository link checked.",
  },
  {
    id: "ctos-zallaevan",
    name: "ctOS",
    author: "zallaevan",
    subcategory: "direct-ctos-replicas",
    type: "repo",
    url: "https://github.com/zallaevan/ctOS",
    description:
      "A replica of the Watch Dogs ctOS operating system.",
    tags: ["watch-dogs", "ui-replica"],
    status: "active",
    lastVerified: "2026-12-12",
    notes: "Seeded from the curated list. Repository link checked.",
  },
  {
    id: "blume-ctos",
    name: "blume-ctOS",
    author: "0nsec",
    subcategory: "direct-ctos-replicas",
    type: "repo",
    url: "https://github.com/0nsec/blume-ctOS",
    description:
      "A replica of Blume's ctOS from the Watch Dogs universe. It is an IoT security web project.",
    tags: ["watch-dogs", "iot", "web"],
    status: "active",
    lastVerified: "2026-12-12",
    notes: "Seeded from the curated list. Repository link checked.",
  },
  {
    id: "ctos-tsm-061",
    name: "ctOS",
    author: "TSM-061",
    subcategory: "direct-ctos-replicas",
    type: "repo",
    url: "https://github.com/TSM-061/ctOS",
    description: "A working fictional interface inspired by ctOS.",
    tags: ["watch-dogs", "ui"],
    status: "active",
    lastVerified: "2026-12-12",
    notes: "Seeded from the curated list. Repository link checked.",
  },
  {
    id: "doctorfree-osint",
    name: "doctorfree/osint",
    author: "doctorfree",
    subcategory: "osint-profiler",
    type: "curated-list",
    url: "https://github.com/doctorfree/osint",
    description:
      "A curated collection of OSINT tools for people search, cameras and IP logging.",
    tags: ["curated", "people-search", "cameras"],
    status: "active",
    lastVerified: "2026-12-12",
    notes: "Seeded from the curated list. Repository link checked.",
  },
  {
    id: "osint-framework",
    name: "OSINT Framework",
    author: "OSINT Framework",
    subcategory: "osint-profiler",
    type: "meta-resource",
    url: "https://osintframework.com",
    description:
      "An interactive tree for discovering free OSINT investigation tools.",
    tags: ["meta", "directory"],
    status: "active",
    lastVerified: "2026-12-12",
    notes: "Seeded from the curated list. Site link checked.",
  },
  {
    id: "insecam",
    name: "Insecam",
    author: "Insecam",
    subcategory: "camera-access",
    type: "web-service",
    url: "https://www.insecam.org",
    description:
      "A directory of publicly accessible online surveillance cameras.",
    tags: ["cameras", "directory"],
    status: "active",
    lastVerified: "2026-12-12",
    notes:
      "Seeded from the curated list. Metadata only; the site is never embedded or proxied.",
  },
  {
    id: "shodan",
    name: "Shodan",
    author: "Shodan",
    subcategory: "camera-access",
    type: "web-service",
    url: "https://www.shodan.io",
    description:
      "A search engine for internet-connected devices, including exposed cameras. API access is on paid tiers.",
    tags: ["cameras", "iot", "search-engine"],
    status: "active",
    lastVerified: "2026-12-12",
    notes:
      "Seeded from the curated list. Metadata only; the site is never embedded or proxied.",
  },
  {
    id: "geoint-camera-tools",
    name: "GEOINT camera tools",
    author: "Unverified",
    subcategory: "camera-access",
    type: "placeholder",
    url: "",
    description:
      "Open-source tools for locating and mapping public cameras. No single authoritative project was confirmed.",
    tags: ["cameras", "geoint", "placeholder"],
    status: "needs-review",
    lastVerified: "2026-12-12",
    notes:
      "Placeholder. Several community camera-mapping projects exist, but none was confirmed as the canonical source. Add a URL after review.",
  },
  {
    id: "peoplescraper",
    name: "PeopleScraper",
    author: "HelloByeLetsNot",
    subcategory: "people-search",
    type: "repo",
    url: "https://github.com/HelloByeLetsNot/PeopleScraper",
    description:
      "A Python program with a graphical interface that searches multiple search engines for a person's name and extra criteria.",
    tags: ["python", "gui", "search-engines"],
    status: "active",
    lastVerified: "2026-12-12",
    notes: "URL resolved from GitHub and matched against the description.",
  },
  {
    id: "querytool",
    name: "Querytool",
    author: "oryon-osint",
    subcategory: "people-search",
    type: "repo",
    url: "https://github.com/oryon-osint/querytool",
    description:
      "A Google Sheets-based OSINT framework for searching people, email addresses, files and other terms.",
    tags: ["google-sheets", "osint-framework", "email"],
    status: "active",
    lastVerified: "2026-12-12",
    notes: "URL resolved from GitHub and matched against the description.",
  },
  {
    id: "fugitive",
    name: "Fugitive",
    author: "RetroPackets",
    subcategory: "people-search",
    type: "repo",
    url: "https://github.com/RetroPackets/Fugitive",
    description:
      "A tool that collects detailed information about subjects for OSINT investigations.",
    tags: ["osint", "investigation", "profiling"],
    status: "active",
    lastVerified: "2026-12-12",
    notes: "URL resolved from GitHub and matched against the description.",
  },
];

/**
 * Check the seed data against the data rules.
 * @param {object[]} [entries]
 * @returns {string[]} A list of problems. An empty list means the data is valid.
 */
export function validateResources(entries = resources) {
  const problems = [];
  const seenIds = new Set();
  const seenUrls = new Set();
  const knownSubcategories = new Set(SUBCATEGORIES.map((item) => item.id));

  entries.forEach((entry, index) => {
    const label = entry.id || `entry ${index + 1}`;

    if (typeof entry.id !== "string" || !/^[a-z0-9-]+$/.test(entry.id)) {
      problems.push(`${label}: id must be a lowercase slug.`);
    } else if (seenIds.has(entry.id)) {
      problems.push(`${label}: duplicate id.`);
    } else {
      seenIds.add(entry.id);
    }

    if (typeof entry.name !== "string" || entry.name.trim() === "") {
      problems.push(`${label}: name is required.`);
    }

    if (typeof entry.author !== "string" || entry.author.trim() === "") {
      problems.push(`${label}: author is required.`);
    }

    if (!knownSubcategories.has(entry.subcategory)) {
      problems.push(`${label}: unknown subcategory "${entry.subcategory}".`);
    }

    if (!RESOURCE_TYPES.includes(entry.type)) {
      problems.push(`${label}: invalid type "${entry.type}".`);
    }

    if (!RESOURCE_STATUSES.includes(entry.status)) {
      problems.push(`${label}: invalid status "${entry.status}".`);
    }

    if (entry.url) {
      if (!/^https:\/\//.test(entry.url)) {
        problems.push(`${label}: url must start with https://.`);
      } else if (seenUrls.has(entry.url)) {
        problems.push(`${label}: duplicate url.`);
      } else {
        seenUrls.add(entry.url);
      }
    } else if (entry.status !== "needs-review") {
      problems.push(`${label}: needs a url or a "needs-review" status.`);
    }

    if (!Array.isArray(entry.tags) || entry.tags.length === 0) {
      problems.push(`${label}: at least one tag is required.`);
    }

    if (!/^\d{4}-\d{2}-\d{2}$/.test(entry.lastVerified)) {
      problems.push(`${label}: lastVerified must be an ISO date.`);
    }

    if (typeof entry.description !== "string" || entry.description.trim() === "") {
      problems.push(`${label}: description is required.`);
    }
  });

  return problems;
}

/** @param {string} id */
export function getSubcategory(id) {
  return SUBCATEGORIES.find((item) => item.id === id);
}
