import assert from 'node:assert/strict';
import { chromium } from 'playwright';

const base = process.argv[2];
const browser = await chromium.launch();
try {
    const page = await browser.newPage();
    const errors = [];
    page.on('websocket', ws => {
        ws.on('socketerror', message => console.log('Order socket error', message));
        ws.on('framereceived', frame => console.log('Order socket received', frame.payload));
    });
    page.on('pageerror', err => errors.push(err.message));
    const response = await page.goto(base + '/orders');
    assert.equal(response.status(), 200);
    assert.equal((await page.request.post(base + '/orders/invalid')).status(), 400);
    if (process.env.BROKER_UNAVAILABLE) {
        await page.getByText('Disconnected').waitFor();
        assert.equal((await page.request.post(base + '/orders/' + crypto.randomUUID())).status(), 503);
        console.log('Unavailable broker produced 503 and the feed disconnected.');
    } else {
        await page.getByText('Ready').waitFor({timeout: 15000});
        const [receipt] = await Promise.all([
            page.waitForResponse(r => r.request().method() === 'POST' && r.url().startsWith(base + '/orders/')),
            page.getByRole('button', {name: 'Place order'}).click(),
        ]);
        assert.equal(receipt.status(), 202);
        const order = new URL(receipt.url()).pathname.split('/').pop();
        await page.getByText('Order ' + order, {exact: true}).waitFor();
        console.log('The RabbitMQ order reached the browser over WebSocket:', order);
    }
    assert.deepEqual(errors, []);
} finally {
    await browser.close();
}
