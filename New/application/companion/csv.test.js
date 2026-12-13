"use strict";

const test = require("node:test");
const assert = require("node:assert/strict");
const audit = require("./csv.js");
const [header, electricity, , water] = audit.sample.split("\r\n");

test("the March sample distinguishes measured zero and an unavailable estimate", () => {
    const { scope, month, records } = audit.parse(audit.sample);
    assert.equal(scope, "HOUSEHOLD");
    assert.equal(month, "2027-03");
    assert.equal(records.length, 4);
    assert.equal(records[2].estimate, null);
    assert.equal(records[3].estimate.coefficient, 0n);
    const total = audit.summarize(records);
    assert.equal(audit.formatAmount(total.CO2, { max: 3 }), "134.608");
    assert.equal(audit.formatAmount(total.CO2E, { max: 3 }), "0");
    assert.equal(audit.formatAmount(total.cost, { fraction: 2, max: 2, prefix: "₹" }), "₹1,504.00");
    assert.equal(total.unavailable, 1);
});

test("reads UTF-8 BOM, quoted commas, escaped quotes and line breaks", () => {
    const altered = electricity.replace("D2 illustrative scenario", '"शहर, ""बिल""\r\nline two"');
    const { records } = audit.parse("\uFEFF" + header + "\n" + altered);
    assert.equal(records[0].source, 'शहर, "बिल"\r\nline two');
});

test("a header-only export has no scope, month or numerical totals", () => {
    const parsed = audit.parse(header + "\r\n");
    assert.deepEqual(parsed, { records: [], scope: null, month: null });
    assert.deepEqual(audit.summarize(parsed.records), { CO2: null, CO2E: null, cost: null, unavailable: 0 });
});

test("opens a Personal export, but rejects mixed month or scope", () => {
    const personal = electricity.replace("HOUSEHOLD", "PERSONAL");
    assert.equal(audit.parse([header, personal].join("\n")).scope, "PERSONAL");
    assert.throws(() => audit.parse([header, personal, water].join("\n")), /one month and one scope/);
    const differentMonth = water.replace("2027-03-15", "2027-02-15");
    assert.throws(() => audit.parse([header, electricity, differentMonth].join("\n")), /one month and one scope/);
});

test("rejects private store schema and corrupt rows", () => {
    assert.throws(() => audit.parse("FOOTPRINT-LENS,2\r\n"), /audit export/);
    assert.throws(() => audit.parse(header + '\n"unclosed'), /inside a quoted field/);
    assert.throws(() => audit.parse(header + '\n"field"x'), /invalid quoted field/);
    assert.throws(() => audit.parse(header + "\n2027-03-15,WATER"), /wrong number of columns/);
    assert.throws(() => audit.parse(header + "\n" + water.replace("2027-03-15", "2027-03-99")), /date is invalid/);
    assert.throws(() => audit.parse(header + "\n" + water.replace("litres", "gallons")), /category or unit/);
    assert.throws(() => audit.parse(header + "\n" + water.replace("UNAVAILABLE,,,,,", "UNAVAILABLE,1,,,,")), /cannot carry/);
});

test("keeps a known zero cost even where electricity emissions are missing", () => {
    const noFactor = "2027-03-15,ELECTRICITY,HOUSEHOLD,28,kWh,UNAVAILABLE,,,,,UNAVAILABLE,,,,,0,0";
    const { records } = audit.parse(header + "\n" + noFactor);
    const totals = audit.summarize(records);
    assert.equal(totals.CO2, null);
    assert.equal(totals.cost.coefficient, 0n);
    assert.equal(audit.formatAmount(totals.cost, { fraction: 2, max: 2, prefix: "₹" }), "₹0.00");
});

test("uses exact decimal aggregation and keeps tiny non-zero estimates recognizable", () => {
    const first = electricity.replace("120.288", "120.100");
    const second = electricity.replace("120.288", "0.00001");
    const { records } = audit.parse([header, first, second].join("\n"));
    assert.equal(audit.formatAmount(audit.summarize(records).CO2), "120.10001");
    assert.equal(audit.formatAmount(records[1].estimate, { max: 3 }), "<0.001");
});

test("enforces both byte-scale and row limits", () => {
    assert.throws(() => audit.parse("a".repeat(audit.MAX_BYTES + 1)), /2 MiB/);
    assert.throws(() => audit.parse([header, ...Array(5001).fill(water)].join("\n")), /5,000 records/);
});
