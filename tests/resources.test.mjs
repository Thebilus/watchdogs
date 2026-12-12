import test from "node:test";
import assert from "node:assert/strict";

import {
  PARENT_CATEGORY,
  RESOURCE_STATUSES,
  RESOURCE_TYPES,
  SUBCATEGORIES,
  resources,
  validateResources,
} from "../src/data/resources.js";

const subcategoryIds = SUBCATEGORIES.map((item) => item.id);

test("the catalog has all 12 entries", () => {
  assert.equal(resources.length, 12);
});

test("the catalog parent and four subcategories are defined", () => {
  assert.equal(PARENT_CATEGORY.id, "osint-ctos-toolkit");
  assert.equal(SUBCATEGORIES.length, 4);
  assert.deepEqual(subcategoryIds, [
    "direct-ctos-replicas",
    "osint-profiler",
    "camera-access",
    "people-search",
  ]);
});

test("every subcategory has at least one entry", () => {
  subcategoryIds.forEach((id) => {
    const count = resources.filter((entry) => entry.subcategory === id).length;
    assert.ok(count > 0, `subcategory ${id} has no entries`);
  });
});

test("every entry has the required fields and a valid type and status", () => {
  resources.forEach((entry) => {
    assert.match(entry.id, /^[a-z0-9-]+$/);
    assert.equal(typeof entry.name, "string");
    assert.ok(entry.name.trim().length > 0);
    assert.equal(typeof entry.author, "string");
    assert.ok(entry.author.trim().length > 0);
    assert.ok(subcategoryIds.includes(entry.subcategory));
    assert.ok(RESOURCE_TYPES.includes(entry.type), `bad type: ${entry.type}`);
    assert.ok(
      RESOURCE_STATUSES.includes(entry.status),
      `bad status: ${entry.status}`,
    );
    assert.ok(Array.isArray(entry.tags) && entry.tags.length > 0);
    assert.match(entry.lastVerified, /^\d{4}-\d{2}-\d{2}$/);
    assert.equal(typeof entry.description, "string");
    assert.ok(entry.description.trim().length > 0);
    assert.equal(typeof entry.notes, "string");
  });
});

test("every entry has a URL or a needs-review status, never both missing", () => {
  resources.forEach((entry) => {
    if (entry.url) {
      assert.match(entry.url, /^https:\/\//, `${entry.id} has a bad URL`);
    } else {
      assert.equal(
        entry.status,
        "needs-review",
        `${entry.id} has no URL and is not marked needs-review`,
      );
    }
  });
});

test("ids and URLs are unique", () => {
  const ids = resources.map((entry) => entry.id);
  const urls = resources
    .map((entry) => entry.url)
    .filter((url) => Boolean(url));

  assert.equal(new Set(ids).size, ids.length);
  assert.equal(new Set(urls).size, urls.length);
});

test("the GEOINT camera entry is an unresolved placeholder", () => {
  const entry = resources.find((item) => item.id === "geoint-camera-tools");
  assert.ok(entry);
  assert.equal(entry.type, "placeholder");
  assert.equal(entry.status, "needs-review");
  assert.equal(entry.url, "");
});

test("resolved people-search URLs point at the intended repositories", () => {
  assert.equal(
    resources.find((entry) => entry.id === "peoplescraper").url,
    "https://github.com/HelloByeLetsNot/PeopleScraper",
  );
  assert.equal(
    resources.find((entry) => entry.id === "querytool").url,
    "https://github.com/oryon-osint/querytool",
  );
  assert.equal(
    resources.find((entry) => entry.id === "fugitive").url,
    "https://github.com/RetroPackets/Fugitive",
  );
});

test("the seed data passes the validator", () => {
  assert.deepEqual(validateResources(), []);
});

test("the validator catches bad seed data", () => {
  const broken = [
    {
      id: "Bad Id",
      name: "",
      author: "",
      subcategory: "unknown",
      type: "app",
      url: "",
      description: "",
      tags: [],
      status: "live",
      lastVerified: "12/12/2026",
      notes: "",
    },
  ];

  const problems = validateResources(broken);
  assert.ok(problems.some((problem) => problem.includes("lowercase slug")));
  assert.ok(problems.some((problem) => problem.includes("unknown subcategory")));
  assert.ok(problems.some((problem) => problem.includes("invalid type")));
  assert.ok(problems.some((problem) => problem.includes("invalid status")));
  assert.ok(problems.some((problem) => problem.includes("needs a url")));
  assert.ok(problems.some((problem) => problem.includes("at least one tag")));
  assert.ok(problems.some((problem) => problem.includes("ISO date")));
});
