import assert from 'node:assert/strict';
import { chromium } from 'playwright';

const base = process.argv[2];
const browser = await chromium.launch();
try {
    const page = await browser.newPage();
    const errors = [];
    page.on('pageerror', error => errors.push(error.message));
    const exchanges = [];
    page.on('websocket', socket => {
        const exchange = {sent: [], received: []};
        exchanges.push(exchange);
        socket.on('framesent', frame => exchange.sent.push(JSON.parse(frame.payload)));
        socket.on('framereceived', frame => exchange.received.push(frame.payload));
    });
    const greetings = new Set();
    for (let visit = 0; visit < 2; visit++) {
        const asset = page.waitForResponse(response => response.url() === base + '/assets/hello.js');
        const response = await page.goto(base + '/hello');
        assert.equal(response.status(), 200);
        assert.equal((await asset).status(), 200);
        await page.waitForSelector('#greeting[data-deliveries="1"]', { timeout: 8000 });
        const greeting = await page.locator('#greeting').innerText();
        assert.match(greeting, /^Hello [0-9a-f-]{36}$/);
        greetings.add(greeting);
        console.log('Rendered page, loaded asset and received correlated reply:', greeting);
    }
    assert.equal(greetings.size, 2);
    assert.equal((await page.request.get(base + '/hello-unknown')).status(), 404);
    await page.close();
    assert.equal(exchanges.length, 2);
    for (const {sent, received} of exchanges) {
        assert.equal(sent.length, 1);
        assert.equal(sent[0].componentId, 'greeting');
        assert.deepEqual(received, ['Hello ' + sent[0].parameters.correlation]);
    }
    assert.deepEqual(errors, []);

} finally {
    await browser.close();
}
