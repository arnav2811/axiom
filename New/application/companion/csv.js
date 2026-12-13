"use strict";

// The companion reads the public projection defined by AuditExport, never LocalStore.
const FootprintAudit = (() => {
    const MAX_BYTES = 2 * 1024 * 1024;
    const MAX_RECORDS = 5000;
    const HEADER = "recorded_on,category,scope,quantity,unit,estimate_status,"
        + "estimated_kg,metric,factor_rate,denominator,factor_status,source,reference_year,"
        + "geography,boundary,tariff_inr_per_kwh,cost_inr";
    const CATEGORIES = Object.freeze({
        ELECTRICITY: { label: "Home electricity", unit: "kWh" },
        TRAVEL: { label: "Travel", unit: "passenger-km" },
        WATER: { label: "Water", unit: "litres" },
        FOOD: { label: "Food", unit: "kg" },
        PACKAGING: { label: "Delivery packaging", unit: "kg" },
        WASTE: { label: "Waste", unit: "kg" },
        REPAIR_REUSE: { label: "Repair or reuse", unit: "items" },
    });
    const FACTOR_STATUS = Object.freeze({
        VERIFIED: "Verified source",
        ILLUSTRATIVE: "Illustrative fixture",
        USER_SUPPLIED: "User-supplied, unverified",
    });
    const SCOPES = Object.freeze({ HOUSEHOLD: "Household", PERSONAL: "Personal" });
    const METRICS = Object.freeze({ CO2: "CO₂", CO2E: "CO₂e" });
    const COLS = HEADER.split(",").length;
    const GROUPED = new Intl.NumberFormat("en-IN");
    const MONTH = new Intl.DateTimeFormat("en-IN", { month: "long", year: "numeric", timeZone: "UTC" });
    const DATE = new Intl.DateTimeFormat("en-IN", {
        day: "numeric", month: "short", year: "numeric", timeZone: "UTC",
    });

    function readRows(text) {
        const rows = [];
        let fields = [];
        let current = "";
        let state = "start";

        function finishField() {
            fields.push(current);
            if (fields.length > COLS) throw new Error("A row contains too many columns.");
            current = "";
            state = "start";
        }

        function finishRow() {
            finishField();
            rows.push(fields);
            fields = [];
            if (rows.length > MAX_RECORDS + 1) throw new Error("The export can contain up to 5,000 records.");
        }

        for (let index = 0; index < text.length; index++) {
            const character = text[index];
            if (state === "quoted") {
                if (character === '"' && text[index + 1] === '"') {
                    current += character;
                    index++;
                } else if (character === '"') {
                    state = "closed";
                } else {
                    current += character;
                }
                continue;
            }
            if (character === ",") {
                finishField();
            } else if (character === "\n" || character === "\r") {
                if (character === "\r" && text[index + 1] === "\n") index++;
                finishRow();
            } else if (state === "closed" || (character === '"' && state !== "start")) {
                throw new Error("The export contains an invalid quoted field.");
            } else if (character === '"') {
                state = "quoted";
            } else {
                current += character;
                state = "plain";
            }
        }
        if (state === "quoted") throw new Error("The export ends inside a quoted field.");
        if (fields.length || state !== "start") finishRow();
        return rows;
    }

    function isDate(value) {
        if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) return false;
        const parsed = new Date(value + "T00:00:00Z");
        return Number.isFinite(parsed.getTime()) && parsed.toISOString().startsWith(value + "T");
    }

    function decimal(value, label) {
        if (value.length > 120 || !/^\d+(?:\.\d+)?$/.test(value)) {
            throw new Error(label + " must be a non-negative decimal.");
        }
        const [whole, fraction = ""] = value.split(".");
        return { coefficient: BigInt(whole + fraction), scale: fraction.length };
    }

    function readRecord(fields, number) {
        if (fields.length !== COLS) throw new Error("Row " + number + " has the wrong number of columns.");
        const [date, category, scope, rawQuantity, unit, availability, rawEstimate, metric, rawRate,
            denominator, factorStatus, source, year, geography, boundary, rawTariff, rawCost] = fields;
        try {
            if (!isDate(date)) throw new Error("The activity date is invalid.");
            if (!Object.hasOwn(SCOPES, scope)) throw new Error("The activity scope is invalid.");
            if (!Object.hasOwn(CATEGORIES, category) || CATEGORIES[category].unit !== unit) {
                throw new Error("The activity category or unit is invalid.");
            }
            const quantity = decimal(rawQuantity, "Quantity");
            if (quantity.coefficient > 1000000n * 10n ** BigInt(quantity.scale)) {
                throw new Error("Quantity exceeds the desktop activity limit.");
            }
            let estimate = null;
            let rate = null;
            if (availability === "AVAILABLE") {
                if (category !== "ELECTRICITY" || !Object.hasOwn(METRICS, metric)
                    || !Object.hasOwn(FACTOR_STATUS, factorStatus) || denominator !== "kWh"
                    || ![source, year, geography, boundary].every(value => value.trim())) {
                    throw new Error("An available estimate needs complete electricity factor and provenance fields.");
                }
                estimate = decimal(rawEstimate, "Estimate");
                rate = decimal(rawRate, "Factor");
                if (rate.coefficient === 0n) throw new Error("The factor must be above zero.");
            } else if (availability !== "UNAVAILABLE" || factorStatus !== "UNAVAILABLE"
                || [rawEstimate, metric, rawRate, denominator, source, year, geography, boundary].some(Boolean)) {
                throw new Error("An unavailable estimate cannot carry a factor or amount.");
            }
            if ((rawTariff || rawCost) && (category !== "ELECTRICITY" || !rawTariff || !rawCost)) {
                throw new Error("A known cost needs both an electricity tariff and a cost.");
            }
            const tariff = rawTariff ? decimal(rawTariff, "Tariff") : null;
            const cost = rawCost ? decimal(rawCost, "Cost") : null;
            return {
                date, category, scope, quantity, unit, estimate, metric, rate,
                factorStatus, source, year, geography, boundary, tariff, cost,
            };
        } catch (error) {
            throw new Error("Row " + number + ". " + error.message);
        }
    }

    function parse(text) {
        if (text.length > MAX_BYTES) throw new Error("Choose a CSV of 2 MiB or smaller.");
        const [header, ...lines] = readRows(text.replace(/^\uFEFF/, ""));
        if (!header || header.length !== COLS || header.join(",") !== HEADER) {
            throw new Error("Choose a Footprint Lens audit export from Monthly review.");
        }
        const records = lines.map((fields, index) => readRecord(fields, index + 2));
        const scope = records[0]?.scope ?? null;
        const month = records[0]?.date.slice(0, 7) ?? null;
        if (records.some(record => record.scope !== scope || record.date.slice(0, 7) !== month)) {
            throw new Error("Use a single export for one month and one scope.");
        }
        return { records, scope, month };
    }

    function add(total, amount) {
        if (total === null) return amount;
        const scale = Math.max(total.scale, amount.scale);
        return {
            coefficient: total.coefficient * 10n ** BigInt(scale - total.scale)
                + amount.coefficient * 10n ** BigInt(scale - amount.scale),
            scale,
        };
    }

    function summarize(records) {
        const total = { CO2: null, CO2E: null, cost: null, unavailable: 0 };
        for (const record of records) {
            if (record.estimate === null) {
                total.unavailable++;
            } else {
                total[record.metric] = add(total[record.metric], record.estimate);
            }
            if (record.cost !== null) total.cost = add(total.cost, record.cost);
        }
        return total;
    }

    function formatAmount(amount, { fraction = 0, max = amount.scale, prefix = "" } = {}) {
        let digits = amount.coefficient;
        let scale = amount.scale;
        if (scale > max) {
            const divisor = 10n ** BigInt(scale - max);
            digits = (digits + divisor / 2n) / divisor;
            scale = max;
        }
        if (digits === 0n && amount.coefficient !== 0n) {
            const minimum = max === 0 ? "1" : "0." + "0".repeat(max - 1) + "1";
            return "<" + prefix + minimum;
        }
        const divisor = 10n ** BigInt(scale);
        const whole = GROUPED.format(digits / divisor);
        const tail = scale === 0 ? "" : (digits % divisor).toString().padStart(scale, "0").replace(/0+$/, "");
        const decimals = tail.padEnd(fraction, "0");
        return prefix + whole + (decimals ? "." + decimals : "");
    }

    // AuditExport projection of the D6 March 2027 Household fictional fixture.
    const sample = HEADER + "\r\n" + [
        "2027-03-04,ELECTRICITY,HOUSEHOLD,168,kWh,AVAILABLE,120.288,CO2,0.716,kWh,ILLUSTRATIVE,D2 illustrative scenario,2026,Fictional household,Purchased electricity,8,1344",
        "2027-03-08,ELECTRICITY,HOUSEHOLD,20,kWh,AVAILABLE,14.320,CO2,0.716,kWh,ILLUSTRATIVE,D2 illustrative scenario,2026,Fictional household,Purchased electricity,8,160",
        "2027-03-15,WATER,HOUSEHOLD,120,litres,UNAVAILABLE,,,,,UNAVAILABLE,,,,,,",
        "2027-03-31,ELECTRICITY,HOUSEHOLD,0,kWh,AVAILABLE,0.000,CO2E,0.820,kWh,ILLUSTRATIVE,D3 illustrative fixture,2026,Fictional household,Purchased electricity,,",
    ].join("\r\n") + "\r\n";

    return {
        MAX_BYTES, CATEGORIES, FACTOR_STATUS, SCOPES, METRICS, sample, parse, summarize, formatAmount,
        formatMonth: value => MONTH.format(new Date(value + "-01T00:00:00Z")),
        formatDate: value => DATE.format(new Date(value + "T00:00:00Z")),
    };
})();

if (typeof module !== "undefined") module.exports = FootprintAudit;
