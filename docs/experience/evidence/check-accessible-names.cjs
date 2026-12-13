// Check semantic navigation on the unpacked viewer. This does not simulate speech.
const { chromium } = require('playwright');
const assert = require('node:assert/strict');

async function check() {
    const browser = await chromium.launch({executablePath: process.env.PLAYWRIGHT_CHROMIUM_EXECUTABLE});
    try {
        const page = await browser.newPage({viewport: { width: 360, height: 740 }, reducedMotion: 'reduce'});
        page.setDefaultTimeout(6000);
        await page.goto(process.argv[2]);
        await page.getByRole('button', {name: 'Open fictional sample'}).click();
        const review = page.getByRole('region', {name: 'Explore records'});
        const tree = await review.ariaSnapshot();
        for (const role of ['searchbox "Search records"', 'combobox "Category"', 'combobox "Emissions estimate"']) {
            assert.ok(tree.includes(role), role);
        }
        await review.getByRole('combobox', {name: 'Emissions estimate'}).selectOption('unavailable');
        assert.equal(await review.getByRole('listitem').count(), 1);
        assert.match(await review.getByRole('status').innerText(), /1/);
        await page.getByRole('button', {name: 'Clear review'}).click();
        assert.equal(await review.count(), 0);
        console.log('PASS: Chromium', browser.version(), 'local server, 360px, reduced motion. Named controls, status, filtered list and removal from the accessibility tree.');
    } finally {
        await browser.close();
    }
}
check().catch(error => { console.error(error); process.exitCode = 1; });
