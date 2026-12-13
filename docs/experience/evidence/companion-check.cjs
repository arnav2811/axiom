const assert = require('node:assert/strict');
const { createServer } = require('node:http');
const { readdir, readFile } = require('node:fs/promises');
const path = require('node:path');
const { chromium } = require('playwright');

const companion = process.env.FOOTPRINT_COMPANION_DIR
    ? path.resolve(process.env.FOOTPRINT_COMPANION_DIR)
    : path.resolve(__dirname, '../../../New/application/companion');
const mimeTypes = {
    '.html': 'text/html; charset=utf-8',
    '.css': 'text/css; charset=utf-8',
    '.js': 'text/javascript; charset=utf-8',
    '.mjs': 'text/javascript; charset=utf-8',
    '.csv': 'text/csv; charset=utf-8',
    '.svg': 'image/svg+xml',
};

async function serveCompanion() {
    const files = new Map();
    for (const filename of await readdir(companion)) {
        const type = mimeTypes[path.extname(filename)];
        if (type) files.set('/' + filename, { type, body: await readFile(path.join(companion, filename)) });
    }
    const server = createServer((request, response) => {
        const route = new URL(request.url, 'http://localhost').pathname;
        const file = files.get(route === '/' ? '/index.html' : route);
        response.writeHead(file ? 200 : 404, { 'Content-Type': file?.type ?? 'text/plain' });
        response.end(file?.body);
    });
    await new Promise((resolve, reject) => {
        server.once('error', reject);
        server.listen(0, '127.0.0.1', resolve);
    });
    return server;
}

async function expectRecords(page, count, scope, period) {
    await page.waitForFunction((expected) => (
        document.querySelectorAll('#record-list details').length === expected
    ), count);
    assert.match(await page.locator('#summary-scope').innerText(), scope);
    assert.match(await page.locator('#summary-period').innerText(), period);
}

async function assertReflow(page, width) {
    const result = await page.evaluate(() => {
        const height = selector => document.querySelector(selector).getBoundingClientRect().height;
        const root = document.documentElement;
        return { width: root.clientWidth, documentWidth: root.scrollWidth,
            sampleHeight: height('#load-demo'), pickerHeight: height('#import-input') };
    });
    assert.equal(result.width, width);
    assert.ok(result.documentWidth <= width, 'Layout scrolls horizontally');
    assert.ok(result.sampleHeight >= 44 && result.pickerHeight >= 44, 'An import target is shorter than 44 CSS pixels');
}

async function keyboardGuide(page) {
    await page.keyboard.press('Tab');
    assert.equal(await page.locator(':focus').getAttribute('href'), '#main-content');
    assert.ok(await page.locator(':focus').evaluate(element => element.matches(':focus-visible')));
    await page.keyboard.press('Enter');
    assert.equal(await page.locator(':focus').getAttribute('id'), 'main-content');
    const detail = page.locator('#record-list details').first();
    await detail.locator('summary').focus();
    await page.keyboard.press('Enter');
    assert.ok(await detail.evaluate(element => element.open), 'Enter did not open record details');
    assert.match(await detail.innerText(), /D2 illustrative scenario/);
    await page.keyboard.press('Enter');
    assert.equal(await detail.evaluate(element => element.open), false);
}

async function demoAndPrivacy(page, fixtures, touch) {
    await expectRecords(page, 4, /household/i, /March 2027|2027-03/i);
    assert.match(await page.locator('#summary-co2').innerText(), /134\.608/);
    assert.match(await page.locator('#summary-co2e').innerText(), /\b0\b/);
    assert.match(await page.locator('#summary-cost').innerText(), /1,504(?:\.00)?/);
    assert.match(await page.locator('#summary-missing').innerText(), /\b1\b/);
    await page.locator('#estimate-filter').selectOption('unavailable');
    await expectRecords(page, 1, /household/i, /March 2027|2027-03/i);
    assert.match(await page.locator('#record-list').innerText(), /water/i);
    await page.locator('#estimate-filter').selectOption('');
    await page.locator('#record-search').fill('electricity');
    await expectRecords(page, 3, /household/i, /March 2027|2027-03/i);
    assert.match(await page.locator('#summary-co2').innerText(), /134\.608/, 'Filters changed source totals');
    await page.locator('#record-search').clear();
    await expectRecords(page, 4, /household/i, /March 2027|2027-03/i);

    const file = page.getByLabel('Choose CSV', { exact: true });
    await file.setInputFiles(path.join(fixtures, 'april-personal.csv'));
    await expectRecords(page, 1, /personal/i, /April 2027|2027-04/i);
    assert.match(await page.locator('#summary-co2e').innerText(), /6\.25/);
    assert.match(await page.locator('#summary-cost').innerText(), /80\.00/);
    const detail = page.locator('#record-list details');
    if (touch) await detail.locator('summary').tap();
    else await detail.locator('summary').click();
    assert.match(await detail.innerText(), /Fictional café, "meter"/);
    assert.match(await detail.innerText(), /<i>literal label<\/i>/);
    assert.equal(await detail.locator('i').count(), 0, 'A provenance value became markup');
    assert.doesNotMatch(await detail.innerText(), /Private fictional note/);

    for (const mixedFile of ['mixed-scope.csv', 'mixed-month.csv']) {
        await file.setInputFiles(path.join(fixtures, mixedFile));
        await page.locator('#import-error').waitFor({ state: 'visible' });
        await expectRecords(page, 1, /personal/i, /April 2027|2027-04/i);
    }
    await file.setInputFiles(path.join(fixtures, 'march-household.csv'));
    await expectRecords(page, 4, /household/i, /March 2027|2027-03/i);
    await page.locator('#import-error').waitFor({ state: 'hidden' });
    await file.setInputFiles(path.join(fixtures, 'empty.csv'));
    await expectRecords(page, 0, /unavailable/i, /unavailable/i);
    assert.match(await page.locator('#record-list').innerText(), /no records/i);
    await page.locator('#import-error').waitFor({ state: 'hidden' });

    await page.locator('#clear-data').focus();
    await page.keyboard.press('Enter');
    await page.locator('#empty-view').waitFor({ state: 'visible' });
    assert.equal(await page.locator(':focus').getAttribute('id'), 'import-input');
    assert.equal(await file.inputValue(), '');
    assert.equal(await page.locator('#record-list > li').count(), 0);
    await page.locator('#load-demo').focus();
    await page.keyboard.press('Enter');
    await expectRecords(page, 4, /household/i, /March 2027|2027-03/i);
}

async function main() {
    assert.ok(process.argv[2], 'Usage: node companion-check.cjs <desktop audit fixture directory> [screenshot directory]');
    const fixtures = path.resolve(process.argv[2]);
    const screenshots = process.argv[3] && path.resolve(process.argv[3]);
    const server = await serveCompanion();
    const url = `http://127.0.0.1:${server.address().port}/`;
    const executablePath = process.env.PLAYWRIGHT_CHROMIUM_EXECUTABLE || undefined;
    let browser;
    try {
        browser = await chromium.launch({ executablePath });
        console.log(`Chromium ${browser.version()} · ${process.platform}/${process.arch}`);
        const viewports = [
            { width: 320, height: 640, touch: true, colorScheme: 'dark' },
            { width: 768, height: 1024, touch: true, colorScheme: 'light' },
            { width: 1440, height: 900, touch: false, colorScheme: 'light' },
        ];
        for (const { width, height, touch, colorScheme } of viewports) {
            const errors = [];
            const externalRequests = [];
            const context = await browser.newContext({
                viewport: { width, height }, hasTouch: touch, isMobile: touch, colorScheme, reducedMotion: 'reduce'
            });
            try {
                await context.route('**/*', async route => {
                    const target = route.request().url();
                    if (target.startsWith(url)) await route.continue();
                    else {
                        externalRequests.push(target);
                        await route.abort();
                    }
                });
                const page = await context.newPage();
                page.setDefaultTimeout(8_000);
                page.on('pageerror', error => errors.push(error.message));
                await page.goto(url);
                await expectRecords(page, 4, /household/i, /March 2027|2027-03/i);
                await assertReflow(page, width);
                await keyboardGuide(page);
                await context.setOffline(true);
                await demoAndPrivacy(page, fixtures, touch);
                await assertReflow(page, width);
                assert.deepEqual(externalRequests, [], 'Companion requested an external resource');
                assert.deepEqual(errors, [], 'Unhandled browser errors');
                assert.deepEqual(await page.evaluate(() => [localStorage.length, sessionStorage.length]), [0, 0]);
                if (screenshots) await page.screenshot({ path: path.join(screenshots, `review-${width}.png`), fullPage: true });
                console.log(`PASS ${width}×${height} (${colorScheme}${touch ? ', touch emulated' : ''}): reflow and 44px import targets, keyboard skip and detail disclosure, offline desktop CSV review, filters, literal provenance, mixed scope and month rejection, empty export, clear and sample recovery. Zero external requests or browser storage.`);
            } finally {
                await context.close();
            }
        }
    } finally {
        await browser?.close();
        await new Promise(resolve => server.close(resolve));
    }
}

main().catch(error => {
    console.error(error);
    process.exitCode = 1;
});
