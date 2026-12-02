import assert from 'node:assert/strict';
import { chromium } from 'playwright';

const base = process.argv[2];
const browser = await chromium.launch();
try {
    const page = await browser.newPage();
    const errors = [];
    page.on('pageerror', error => errors.push(error.message));
    const first = await page.goto(base);
    assert.equal(first.status(), 200);
    await page.getByRole('link', {name: 'Field notebook'}).click();
    assert.equal(new URL(page.url()).pathname, '/products/notebook');
    assert.equal((await page.reload()).status(), 200);

    const panel = page.getByRole('button', {name: 'Notebook specifications'});
    await panel.click();
    await page.locator('mat-expansion-panel-header[aria-expanded="true"]').waitFor();
    await page.getByText('48 numbered pages').waitFor({state: 'visible'});

    assert.equal(await page.locator('#quantity').innerText(), '1');
    await page.getByRole('button', {name: 'Add another notebook'}).click();
    await page.locator('#quantity', {hasText: '2'}).waitFor();

    const email = page.getByRole('textbox', {name: 'Email address'});
    await email.fill('invalid');
    await email.blur();
    const validation = page.getByText('Enter a valid email address');
    await validation.waitFor({state: 'visible'});
    await email.fill('reader@example.org');
    await email.blur();
    await validation.waitFor({state: 'hidden'});

    for (const [button, id, expected] of [
        ['Check stock', 'notebook', '12 notebooks available'],
        ['Check unavailable stock', 'missing', 'Stock unavailable'],
    ]) {
        const [response] = await Promise.all([
            page.waitForResponse(r => r.url() === base + '/graphql'),
            page.getByRole('button', {name: button, exact: true}).click(),
        ]);
        assert.equal(response.request().postDataJSON().variables.id, id);
        assert.equal(response.status(), 200);
        await page.locator('#stock-result', {hasText: expected}).waitFor({state: 'visible'});
    }
    assert.deepEqual(errors, []);
    console.log('Catalog navigation, deep link, Material panel, email validation and GraphQL success/error passed.');
} finally {
    await browser.close();
}
