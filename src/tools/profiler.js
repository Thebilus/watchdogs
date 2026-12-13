/**
 * Profiler demo (Strategy A, from scratch).
 *
 * The FiveM ctOS resource cannot run outside a GTA V server and has no
 * license, so no code is taken from it. This module rebuilds the "target card"
 * idea with deterministic demo data. It is a UI demo: no real person, no
 * network call and no personal data.
 */

export const DEMO_NOTE =
  "DEMO DATA // Generated locally from the seed text. Not a real person.";

function hash(text) {
  let value = 0x811c9dc5;
  for (let index = 0; index < text.length; index += 1) {
    value ^= text.charCodeAt(index);
    value = Math.imul(value, 0x01000193);
  }
  return value >>> 0;
}

const JOBS = [
  ["Security analyst", "Blume CtOS"],
  ["Field technician", "DedSec supply"],
  ["Data courier", "Merlaut Logistics"],
  ["Systems engineer", "Chicago Grid"],
  ["Camera operator", "Traffic Control"],
  ["Network architect", "Nudle Mirror"],
  ["Logistics planner", "Rossi-Fremont"],
  ["Fixer", "The Bunker"],
];

const DISTRICTS = [
  "The Loop",
  "Parker Square",
  "Mad Mile",
  "Brandon Docks",
  "Pawnee",
  "Wards Island",
];

const RISKS = ["LOW", "GUARDED", "ELEVATED", "CRITICAL"];

/**
 * Build one demo target card.
 * @param {string} seed Name or handle. Empty input uses "unknown".
 */
export function buildProfile(seed) {
  const clean = String(seed || "unknown").trim().toLowerCase() || "unknown";
  const base = hash(clean);
  const pick = (salt, length) => base + salt * 2654435761;

  const [job, employer] = JOBS[pick(1) % JOBS.length];
  const age = 21 + (pick(2) % 45);
  const income = 24000 + (pick(3) % 165000);
  const balance = 120 + (pick(4) % 42000);
  const district = DISTRICTS[pick(5) % DISTRICTS.length];
  const risk = RISKS[pick(6) % RISKS.length];
  const cameraLinks = 2 + (pick(7) % 9);
  const associates = pick(8) % 6;

  return {
    seed: clean,
    job,
    employer,
    age,
    income,
    balance,
    district,
    risk,
    cameraLinks,
    associates,
    note: DEMO_NOTE,
  };
}

const money = (value) =>
  `$${value.toLocaleString("en-US", { maximumFractionDigits: 0 })}`;

export const profilerTool = {
  id: "profiler-demo",
  name: "Profiler (demo)",
  category: "direct-ctos-replicas",
  status: "integrated",
  capabilities: ["target card", "offline", "demo data"],
  license: "Original work. No third-party code.",
  source: "",
  note: "Rebuilds the ctOS target-card view with generated demo data.",
  isAvailable: () => true,
  healthCheck: () => ({ ok: true, detail: "Local module. No network." }),
  launch(input) {
    const profile = buildProfile(input);
    return { status: "ok", summary: `Target card built for ${profile.seed}.`, data: profile };
  },
  render(container, { run }) {
    container.innerHTML = `
      <form class="tool-form" data-form>
        <label class="field">
          <span>Seed text (name or handle)</span>
          <input name="seed" value="Aiden Pearce" maxlength="48" autocomplete="off" spellcheck="false" />
        </label>
        <button class="btn btn--run" type="submit">Build target card</button>
      </form>
      <p class="tool-hint">${DEMO_NOTE}</p>
      <div class="tool-output" data-output hidden></div>`;

    const form = container.querySelector("[data-form]");
    const output = container.querySelector("[data-output]");

    form.addEventListener("submit", async (event) => {
      event.preventDefault();
      const seed = new FormData(form).get("seed");
      const result = await run({ seed });
      renderProfile(output, result, seed);
    });
  },
};

function renderProfile(output, result, seed) {
  output.hidden = false;
  if (result.status !== "ok") {
    output.innerHTML = `<p class="tool-error">${escape(result.error || "No result.")}</p>`;
    return;
  }
  const p = result.data;
  output.innerHTML = `
    <div class="profile">
      <div class="profile__head">
        <p class="micro-label">TARGET // ${escape(p.seed.toUpperCase())}</p>
        <span class="badge badge--risk">${escape(p.risk)}</span>
      </div>
      <dl class="profile__grid">
        <div><dt>AGE</dt><dd>${p.age}</dd></div>
        <div><dt>OCCUPATION</dt><dd>${escape(p.job)}</dd></div>
        <div><dt>EMPLOYER</dt><dd>${escape(p.employer)}</dd></div>
        <div><dt>DISTRICT</dt><dd>${escape(p.district)}</dd></div>
        <div><dt>INCOME</dt><dd>${money(p.income)}</dd></div>
        <div><dt>BANK BALANCE</dt><dd>${money(p.balance)}</dd></div>
        <div><dt>CAMERA LINKS</dt><dd>${p.cameraLinks}</dd></div>
        <div><dt>ASSOCIATES</dt><dd>${p.associates}</dd></div>
      </dl>
      <p class="tool-hint">${DEMO_NOTE}</p>
    </div>`;
  output.dataset.seed = seed;
}

function escape(value) {
  return String(value).replace(/[&<>"']/g, (char) =>
    ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[char],
  );
}
