import test from "node:test";
import assert from "node:assert/strict";

import { SUBCATEGORIES } from "../src/data/resources.js";
import {
  STATUS_LABELS,
  TOOL_STATUSES,
  createAuditLog,
  createToolRegistry,
  validateTool,
  validateTools,
} from "../src/tools/adapter.js";
import { searchCatalog } from "../src/tools/catalog-tool.js";
import { buildProfile } from "../src/tools/profiler.js";
import { buildQueries, engineUrl, queryBuilderTool } from "../src/tools/query-builder.js";
import { createTools } from "../src/tools/registry.js";
import {
  createShodanTool,
  readKey,
  saveKey,
  searchHosts,
} from "../src/tools/shodan.js";

function memoryStorage() {
  const data = new Map();
  return {
    getItem: (key) => (data.has(key) ? data.get(key) : null),
    setItem: (key, value) => data.set(key, String(value)),
    removeItem: (key) => data.delete(key),
  };
}

const tools = createTools({ storage: null });

test("every registered tool passes the adapter contract", () => {
  assert.deepEqual(validateTools(tools), []);
});

test("tool ids are unique and every tool has a resolvable status", () => {
  const ids = tools.map((tool) => tool.id);
  assert.equal(new Set(ids).size, ids.length);

  const registry = createToolRegistry(tools);
  tools.forEach((tool) => {
    assert.equal(validateTool(tool).length, 0);
    assert.ok(TOOL_STATUSES.includes(tool.status));
    const status = registry.statusOf(tool.id);
    assert.ok(TOOL_STATUSES.includes(status), `${tool.id} has status ${status}`);
    assert.ok(STATUS_LABELS[status], `${tool.id} has no status label`);
  });
});

test("the registry reports an unknown tool as blocked", () => {
  const registry = createToolRegistry(tools);
  assert.equal(registry.statusOf("not-a-tool"), "blocked");
});

test("every catalog category has at least one tool", () => {
  SUBCATEGORIES.forEach((category) => {
    const count = tools.filter((tool) => tool.category === category.id).length;
    assert.ok(count > 0, `category ${category.id} has no tool`);
  });
});

test("blocked and external tools do not run local code", async () => {
  const audit = createAuditLog(memoryStorage());
  const registry = createToolRegistry(tools, { audit });

  const blocked = await registry.launch("fivem-ctos", "");
  assert.equal(blocked.status, "blocked");
  assert.ok(blocked.error.length > 0);

  const external = await registry.launch("insecam", "");
  assert.equal(external.status, "external");
  assert.match(external.url, /^https:\/\//);

  const missing = await registry.launch("does-not-exist", "");
  assert.equal(missing.status, "error");

  const outcomes = audit.all().map((entry) => entry.outcome);
  assert.deepEqual(outcomes, ["blocked", "external", "unknown-tool"]);
});

test("the catalog tool returns real matches", async () => {
  const registry = createToolRegistry(tools);
  const result = await registry.launch("catalog-search", { query: "camera" });
  assert.equal(result.status, "ok");
  assert.ok(result.data.length > 0);
  assert.ok(result.data.some((entry) => entry.id === "insecam"));
  assert.ok(
    result.data.every((entry) =>
      [entry.name, entry.author, entry.description, ...entry.tags]
        .join(" ")
        .toLowerCase()
        .includes("camera"),
    ),
  );
  assert.equal(searchCatalog("").length, 0);
});

test("the profiler demo is deterministic and bounded", () => {
  const first = buildProfile("Aiden Pearce");
  const second = buildProfile("aiden pearce");
  assert.deepEqual(first, second);
  assert.ok(first.age >= 21 && first.age <= 65);
  assert.ok(["LOW", "GUARDED", "ELEVATED", "CRITICAL"].includes(first.risk));
  assert.equal(first.note.startsWith("DEMO DATA"), true);
  assert.notEqual(buildProfile("Clara Lille").seed, first.seed);
});

test("the query builder quotes fields and builds engine links", () => {
  const queries = buildQueries({
    name: "John Smith",
    username: "@jsmith",
    email: "j@example.com",
    location: "Chicago",
    platform: "github.com",
  });

  assert.ok(queries.length >= 4);
  assert.ok(queries.some((item) => item.query === '"John Smith" Chicago'));
  assert.ok(queries.some((item) => item.query === '"jsmith" site:github.com'));

  const url = engineUrl("duckduckgo", '"John Smith"');
  assert.match(url, /^https:\/\/duckduckgo\.com\/\?q=/);
  assert.ok(url.includes(encodeURIComponent('"John Smith"')));

  const empty = queryBuilderTool.launch({});
  assert.equal(empty.status, "error");
});

test("Shodan stays in needs-config until a key is saved", async () => {
  const storage = memoryStorage();
  const tool = createShodanTool(storage);
  const registry = createToolRegistry([tool]);

  assert.equal(tool.isAvailable(), false);
  assert.equal(registry.statusOf(tool.id), "needs-config");

  const withoutKey = await registry.launch(tool.id, { query: "apache" });
  assert.equal(withoutKey.status, "needs-config");

  saveKey(storage, "TESTKEY");
  assert.equal(readKey(storage), "TESTKEY");
  assert.equal(tool.isAvailable(), true);
  assert.equal(registry.statusOf(tool.id), "integrated");
  saveKey(storage, "");
  assert.equal(tool.isAvailable(), false);
});

test("the Shodan client maps API results and rejects a bad key", async () => {
  const okFetch = async () => ({
    ok: true,
    status: 200,
    json: async () => ({
      total: 2,
      matches: [
        { ip_str: "192.0.2.1", port: 80, org: "Example", product: "nginx", location: { country_name: "US" } },
        { ip_str: "192.0.2.2", port: 443, org: "Example", product: "", location: {} },
      ],
    }),
  });

  const result = await searchHosts({ query: "country:US", key: "TEST", fetchImpl: okFetch, now: 1e12 });
  assert.equal(result.total, 2);
  assert.equal(result.matches[0].ip, "192.0.2.1");

  const badFetch = async () => ({ ok: false, status: 401, json: async () => ({}) });
  await assert.rejects(
    () => searchHosts({ query: "country:US", key: "BAD", fetchImpl: badFetch, now: 2e12 }),
    /rejected/,
  );

  await assert.rejects(
    () => searchHosts({ query: "country:US", key: "", fetchImpl: okFetch }),
    /API key/,
  );
});
