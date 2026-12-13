import {
  PARENT_CATEGORY,
  SUBCATEGORIES,
  resources,
} from "./data/resources.js";
import { mountToolsHub } from "./tools/hub.js";
import { MatrixBackground } from "./ui/matrix-background.js";
import {
  BootSequence,
  GlitchText,
  HudPanel,
  ScanlineOverlay,
  ScrambleText,
  setupPointerGlow,
  startClock,
} from "./ui/effects.js";

const NOTICE_KEY = "osint-toolkit.notice-dismissed";
const SORT_OPTIONS = [
  { id: "name-asc", label: "Name, A to Z" },
  { id: "name-desc", label: "Name, Z to A" },
  { id: "author-asc", label: "Author, A to Z" },
  { id: "type-asc", label: "Type" },
  { id: "status-asc", label: "Status" },
  { id: "verified-desc", label: "Last verified, newest" },
];
const TYPE_LABELS = {
  repo: "Repo",
  "web-service": "Web service",
  "curated-list": "Curated list",
  "meta-resource": "Meta-resource",
  placeholder: "Placeholder",
};
const STATUS_LABELS = {
  active: "Active",
  archived: "Archived",
  "needs-review": "Needs review",
};

const state = {
  q: "",
  sub: "all",
  tag: "",
  sort: "name-asc",
};

let lastScrambledSub = null;
let wipeTimer = 0;

const nodes = {
  notice: document.getElementById("notice"),
  noticeDismiss: document.getElementById("notice-dismiss"),
  search: document.getElementById("search"),
  sort: document.getElementById("sort"),
  subFilters: document.getElementById("subcategory-filters"),
  tagFilters: document.getElementById("tag-filters"),
  groups: document.getElementById("groups"),
  resultCount: document.getElementById("result-count"),
  empty: document.getElementById("empty"),
  reset: document.getElementById("reset-filters"),
  boot: document.getElementById("boot"),
  brandTitle: document.getElementById("brand-title"),
  matrix: document.getElementById("matrix"),
};

const escapeHtml = (value) =>
  String(value).replace(
    /[&<>"']/g,
    (char) =>
      ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#39;",
      })[char],
  );

function readParams() {
  const params = new URLSearchParams(window.location.search);
  const sub = params.get("sub");
  const tag = params.get("tag");
  const q = params.get("q");
  const sort = params.get("sort");

  if (SUBCATEGORIES.some((item) => item.id === sub)) state.sub = sub;
  if (tag) state.tag = tag;
  if (q) state.q = q;
  if (SORT_OPTIONS.some((item) => item.id === sort)) state.sort = sort;
}

function writeParams() {
  const params = new URLSearchParams();
  if (state.q) params.set("q", state.q);
  if (state.sub !== "all") params.set("sub", state.sub);
  if (state.tag) params.set("tag", state.tag);
  if (state.sort !== "name-asc") params.set("sort", state.sort);

  const query = params.toString();
  const url = query ? `${window.location.pathname}?${query}` : window.location.pathname;
  window.history.replaceState(null, "", url);
}

function tagCounts(entries) {
  const counts = new Map();
  entries.forEach((entry) => {
    entry.tags.forEach((tag) => counts.set(tag, (counts.get(tag) || 0) + 1));
  });
  return [...counts.entries()].sort((a, b) => a[0].localeCompare(b[0]));
}

function filteredEntries() {
  const query = state.q.trim().toLowerCase();

  return resources.filter((entry) => {
    if (state.sub !== "all" && entry.subcategory !== state.sub) return false;
    if (state.tag && !entry.tags.includes(state.tag)) return false;
    if (!query) return true;

    return [
      entry.name,
      entry.author,
      entry.type,
      entry.status,
      entry.description,
      ...entry.tags,
    ]
      .join(" ")
      .toLowerCase()
      .includes(query);
  });
}

function sortEntries(entries) {
  const sorted = [...entries];

  sorted.sort((a, b) => {
    switch (state.sort) {
      case "name-desc":
        return b.name.localeCompare(a.name);
      case "author-asc":
        return a.author.localeCompare(b.author) || a.name.localeCompare(b.name);
      case "type-asc":
        return (
          TYPE_LABELS[a.type].localeCompare(TYPE_LABELS[b.type]) ||
          a.name.localeCompare(b.name)
        );
      case "status-asc":
        return (
          a.status.localeCompare(b.status) || a.name.localeCompare(b.name)
        );
      case "verified-desc":
        return (
          b.lastVerified.localeCompare(a.lastVerified) ||
          a.name.localeCompare(b.name)
        );
      default:
        return a.name.localeCompare(b.name);
    }
  });

  return sorted;
}

function renderSubcategoryFilters() {
  const allCount = resources.length;
  const options = [{ id: "all", label: "All resources", count: allCount }].concat(
    SUBCATEGORIES.map((item) => ({
      id: item.id,
      label: item.label,
      count: resources.filter((entry) => entry.subcategory === item.id).length,
    })),
  );

  nodes.subFilters.innerHTML = options
    .map(
      (option) => `
        <button
          class="chip"
          type="button"
          data-sub="${escapeHtml(option.id)}"
          aria-pressed="${state.sub === option.id}"
        >
          ${escapeHtml(option.label)}
          <span class="chip__count">${option.count}</span>
        </button>`,
    )
    .join("");
}

function renderTagFilters() {
  const counts = tagCounts(resources);
  const chips = counts
    .map(
      ([tag, count]) => `
        <button
          class="chip"
          type="button"
          data-tag="${escapeHtml(tag)}"
          aria-pressed="${state.tag === tag}"
          aria-label="Filter by tag ${escapeHtml(tag)}, ${count} ${
            count === 1 ? "resource" : "resources"
          }"
        >
          #${escapeHtml(tag)}
          <span class="chip__count">${count}</span>
        </button>`,
    )
    .join("");

  nodes.tagFilters.innerHTML =
    `<button class="chip" type="button" data-tag="" aria-pressed="${
      state.tag === ""
    }">All tags</button>` + chips;
}

function renderCard(entry) {
  const typeLabel = TYPE_LABELS[entry.type] || entry.type;
  const statusLabel = STATUS_LABELS[entry.status] || entry.status;

  const tags = entry.tags
    .map(
      (tag) => `
        <li>
          <button
            class="card__tag"
            type="button"
            data-tag="${escapeHtml(tag)}"
            aria-label="Filter by tag ${escapeHtml(tag)}"
          >#${escapeHtml(tag)}</button>
        </li>`,
    )
    .join("");

  const action = entry.url
    ? `<a
          class="open"
          href="${escapeHtml(entry.url)}"
          target="_blank"
          rel="noopener noreferrer"
          aria-label="Open ${escapeHtml(entry.name)} in a new tab"
        >Open <span aria-hidden="true">↗</span></a>`
    : `<span class="open open--disabled" aria-label="No link available for ${escapeHtml(
        entry.name,
      )}">No link yet</span>`;

  return `
    <li>
      <article class="card ${entry.status === "needs-review" ? "card--needs-review" : ""}">
        <div class="card__meta" aria-hidden="true">
          <span>ID // ${escapeHtml(entry.id.toUpperCase())}</span>
          <span class="dot${entry.status === "active" ? " dot--live" : ""}"></span>
        </div>
        <div class="card__top">
          <div>
            <h3 class="card__title">${escapeHtml(entry.name)}</h3>
            <p class="card__author">${escapeHtml(entry.author)}</p>
          </div>
        </div>
        <div class="card__badges">
          <span class="badge">${escapeHtml(typeLabel)}</span>
          <span
            class="badge badge--${escapeHtml(entry.status)}"
            ${entry.status === "needs-review" ? 'title="This entry is not verified yet."' : ""}
          >${escapeHtml(statusLabel)}</span>
        </div>
        <p class="card__description">${escapeHtml(entry.description)}</p>
        <ul class="card__tags" aria-label="Tags">${tags}</ul>
        <div class="card__footer">
          <span class="card__verified">Checked ${escapeHtml(entry.lastVerified)}</span>
          ${action}
        </div>
      </article>
    </li>`;
}

function renderGroups(entries) {
  const sections = SUBCATEGORIES.map((category, index) => {
    if (state.sub !== "all" && state.sub !== category.id) return "";

    const items = sortEntries(
      entries.filter((entry) => entry.subcategory === category.id),
    );

    if (items.length === 0) return "";

    const sectionNumber = String(index + 1).padStart(2, "0");

    return `
      <section class="group" aria-labelledby="group-${category.id}">
        <div class="group__strip" aria-hidden="true">
          <span>SECTION ${sectionNumber} // NODE INDEX</span>
          <span>${items.length} ${items.length === 1 ? "NODE" : "NODES"} // STATUS READOUT</span>
        </div>
        <div class="group__head">
          <h2 id="group-${category.id}">${escapeHtml(category.label)}</h2>
          <span class="chip__count">${items.length}</span>
        </div>
        <p class="group__description">${escapeHtml(category.description)}</p>
        <ul class="cards">${items.map(renderCard).join("")}</ul>
      </section>`;
  }).join("");

  nodes.groups.innerHTML = sections;

  if (state.sub !== lastScrambledSub) {
    nodes.groups.querySelectorAll(".group__head h2").forEach((heading) => {
      ScrambleText.run(heading);
    });
    lastScrambledSub = state.sub;
  }
}

function playWipe() {
  nodes.groups.classList.remove("is-wiping");
  void nodes.groups.offsetWidth;
  nodes.groups.classList.add("is-wiping");
  window.clearTimeout(wipeTimer);
  wipeTimer = window.setTimeout(() => {
    nodes.groups.classList.remove("is-wiping");
  }, 420);
}

function render() {
  const entries = filteredEntries();
  const categoryLabel =
    state.sub === "all"
      ? PARENT_CATEGORY.label
      : SUBCATEGORIES.find((item) => item.id === state.sub)?.label ??
        PARENT_CATEGORY.label;

  renderSubcategoryFilters();
  renderTagFilters();
  renderGroups(entries);

  const total = resources.length;
  nodes.resultCount.textContent =
    entries.length === total
      ? `${total} resources in ${categoryLabel}`
      : `${entries.length} of ${total} resources in ${categoryLabel}`;

  nodes.empty.hidden = entries.length !== 0;
  nodes.search.value = state.q;
  nodes.sort.value = state.sort;
  writeParams();
}

function setFilter(patch) {
  const visualChange = Object.keys(patch).some((key) => key !== "q");
  Object.assign(state, patch);
  render();
  if (visualChange) playWipe();
}

function focusFilter(container, attribute, value) {
  const button = document.querySelector(
    `#${container} [${attribute}="${CSS.escape(value)}"]`,
  );
  if (button) button.focus();
}

function dismissNotice() {
  nodes.notice.hidden = true;
  try {
    window.localStorage.setItem(NOTICE_KEY, "true");
  } catch {
    /* Storage can be unavailable in private mode. The notice stays hidden. */
  }
}

nodes.search.addEventListener("input", (event) => {
  setFilter({ q: event.target.value });
});

nodes.sort.addEventListener("change", (event) => {
  setFilter({ sort: event.target.value });
});

nodes.subFilters.addEventListener("click", (event) => {
  const button = event.target.closest("[data-sub]");
  if (!button) return;
  setFilter({ sub: button.dataset.sub });
  focusFilter("subcategory-filters", "data-sub", state.sub);
});

nodes.tagFilters.addEventListener("click", (event) => {
  const button = event.target.closest("[data-tag]");
  if (!button) return;
  setFilter({ tag: button.dataset.tag });
  focusFilter("tag-filters", "data-tag", state.tag);
});

nodes.groups.addEventListener("click", (event) => {
  const button = event.target.closest(".card__tag");
  if (!button) return;
  setFilter({ tag: button.dataset.tag });
  focusFilter("tag-filters", "data-tag", state.tag);
});

nodes.reset.addEventListener("click", () => {
  setFilter({ q: "", sub: "all", tag: "", sort: "name-asc" });
});

nodes.noticeDismiss.addEventListener("click", dismissNotice);

let noticeDismissed = false;
try {
  noticeDismissed = window.localStorage.getItem(NOTICE_KEY) === "true";
} catch {
  noticeDismissed = false;
}
nodes.notice.hidden = noticeDismissed;

readParams();
render();

/* Presentation layer only. App state, data and filters are untouched. */
mountToolsHub();
HudPanel.mountAll();
ScanlineOverlay.mount();
GlitchText.bindHover(document);
startClock();
setupPointerGlow();
new MatrixBackground(nodes.matrix).start();

const boot = new BootSequence(nodes.boot, {
  onFinish: () => {
    ScrambleText.run(nodes.brandTitle);
    GlitchText.flicker(nodes.brandTitle);
  },
});
boot.start();
