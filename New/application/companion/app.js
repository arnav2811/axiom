"use strict";

(() => {
    const {
        CATEGORIES, SCOPES, METRICS, FACTOR_STATUS, MAX_BYTES,
        parse, sample, summarize, formatAmount, formatMonth, formatDate,
    } = FootprintAudit;
    const byId = id => document.getElementById(id);
    const picker = byId("import-input");
    const search = byId("record-search");
    const category = byId("category-filter");
    const availability = byId("estimate-filter");
    const list = byId("record-list");
    const status = byId("import-status");
    const alert = byId("import-error");
    const showMore = byId("more-records");
    const PAGE_SIZE = 40;
    let dataset = null;
    let limit = PAGE_SIZE;
    let loadSequence = 0;

    function element(tag, className, text) {
        const view = document.createElement(tag);
        if (className) view.className = className;
        if (text !== undefined) view.textContent = text;
        return view;
    }

    function kg(amount) {
        return amount === null ? "Unavailable" : formatAmount(amount, { max: 3 }) + " kg";
    }

    function inr(amount) {
        return amount === null ? "Unavailable" : formatAmount(amount, { fraction: 2, max: 2, prefix: "₹" });
    }

    function field(label, value) {
        const line = element("div");
        line.append(element("dt", "", label), element("dd", "", value));
        return line;
    }

    function recordCard(record) {
        const card = element("li");
        const disclosure = element("details", "record");
        const heading = element("summary", "record-heading");
        const identity = element("span", "record-identity");
        identity.append(element("span", "record-title", CATEGORIES[record.category].label),
            element("span", "record-date", formatDate(record.date)));
        const estimate = record.estimate === null
            ? element("strong", "record-estimate is-unavailable", "Emissions unavailable")
            : element("strong", "record-estimate", kg(record.estimate) + " " + METRICS[record.metric]);
        heading.append(identity, estimate);
        const details = element("dl", "record-details");
        details.append(field("Activity quantity", formatAmount(record.quantity) + " " + record.unit),
            field("Scope", SCOPES[record.scope]));
        if (record.estimate === null) {
            details.append(field("Emission estimate", "Unavailable. No compatible factor was in the export."));
        } else {
            details.append(field("Factor", formatAmount(record.rate) + " kg " + METRICS[record.metric] + "/kWh"),
                field("Factor status", FACTOR_STATUS[record.factorStatus]),
                field("Source", record.source), field("Reference year", record.year),
                field("Geography", record.geography), field("Boundary", record.boundary));
        }
        if (record.category === "ELECTRICITY") {
            details.append(field("Electricity cost", inr(record.cost)));
            if (record.tariff !== null) details.append(field("Tariff", "₹" + formatAmount(record.tariff) + "/kWh"));
        }
        disclosure.append(heading, details);
        card.append(disclosure);
        return card;
    }

    function renderRecords(revealedIndex = null) {
        if (dataset === null) {
            list.replaceChildren();
            byId("record-count").textContent = "";
            if (showMore) showMore.hidden = true;
            return;
        }
        const terms = search.value.trim().toLowerCase().split(/\s+/).filter(Boolean);
        const records = dataset.records.filter(record =>
            (!category.value || record.category === category.value)
            && (!availability.value || (record.estimate === null ? "unavailable" : "available") === availability.value)
            && terms.every(term => record.searchText.includes(term)));
        const cards = records.slice(0, limit).map(recordCard);
        if (cards.length) {
            list.replaceChildren(...cards);
        } else {
            const message = dataset.records.length ? "No records match your filters." : "This export has no records.";
            list.replaceChildren(element("li", "empty-results", message));
        }
        byId("record-count").textContent = "Showing " + cards.length + " of " + records.length + " matching records";
        if (showMore) showMore.hidden = records.length <= limit;
        if (revealedIndex !== null) cards[revealedIndex]?.querySelector("summary").focus();
    }

    function render() {
        byId("loaded-view").hidden = dataset === null;
        byId("empty-view").hidden = dataset !== null;
        const records = dataset?.records ?? [];
        const totals = summarize(records);
        byId("dataset-name").textContent = dataset?.name ?? "";
        byId("summary-period").textContent = dataset?.month ? formatMonth(dataset.month) : "Unavailable";
        byId("summary-scope").textContent = dataset?.scope ? SCOPES[dataset.scope] : "Unavailable";
        byId("summary-co2").textContent = kg(totals.CO2);
        byId("summary-co2e").textContent = kg(totals.CO2E);
        byId("summary-cost").textContent = inr(totals.cost);
        byId("summary-missing").textContent = totals.unavailable.toString();
        byId("summary-count").textContent = records.length.toString();
        byId("clear-data").disabled = dataset === null;

        category.replaceChildren(new Option("All categories", ""));
        const represented = new Set(records.map(record => record.category));
        for (const [key, { label }] of Object.entries(CATEGORIES)) {
            if (represented.has(key)) category.add(new Option(label, key));
        }
        search.value = "";
        availability.value = "";
        limit = PAGE_SIZE;
        renderRecords();
    }

    function resetError() {
        alert.hidden = true;
        alert.textContent = "";
    }

    function load(text, name, demo = false) {
        const parsed = parse(text);
        const records = parsed.records.map(record => ({
            ...record,
            searchText: [record.date, formatDate(record.date), CATEGORIES[record.category].label,
                formatAmount(record.quantity), record.unit, SCOPES[record.scope], record.source,
                record.year, record.geography, record.boundary, FACTOR_STATUS[record.factorStatus],
                METRICS[record.metric], record.metric].join(" ").toLowerCase(),
        }));
        dataset = { ...parsed, name, records };
        resetError();
        render();
        const count = records.length === 1 ? "1 record" : records.length + " records";
        status.textContent = (demo ? "Fictional sample open. " : "Export open on this device. ") + count + ".";
    }

    async function readFile(file) {
        const sequence = ++loadSequence;
        resetError();
        status.textContent = "Reading the selected export…";
        try {
            if (file.size > MAX_BYTES) throw new Error("Choose a CSV of 2 MiB or smaller.");
            const bytes = await file.arrayBuffer();
            if (sequence !== loadSequence) return;
            let content;
            try {
                content = new TextDecoder("utf-8", { fatal: true }).decode(bytes);
            } catch {
                throw new Error("The export must use UTF-8 text.");
            }
            load(content, file.name);
        } catch (error) {
            if (sequence !== loadSequence) return;
            alert.textContent = "Could not open the export. " + error.message;
            alert.hidden = false;
            status.textContent = dataset ? "The previous view is still open." : "No export is open.";
        }
    }

    picker.addEventListener("change", () => {
        const file = picker.files[0];
        if (!file) return;
        picker.value = "";
        readFile(file);
    });
    byId("load-demo").addEventListener("click", () => {
        loadSequence++;
        load(sample, "Fictional March sample", true);
    });
    byId("clear-data").addEventListener("click", () => {
        loadSequence++;
        dataset = null;
        picker.value = "";
        resetError();
        render();
        status.textContent = "View cleared. No export is open.";
        picker.focus();
    });
    for (const control of [search, category, availability]) {
        control.addEventListener(control === search ? "input" : "change", () => {
            limit = PAGE_SIZE;
            renderRecords();
        });
    }
    showMore?.addEventListener("click", () => {
        const previousLimit = limit;
        limit += PAGE_SIZE;
        renderRecords(previousLimit);
    });

    load(sample, "Fictional March sample", true);
})();
