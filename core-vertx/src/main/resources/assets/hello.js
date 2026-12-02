const socket = new WebSocket(new URL("/events", location.href.replace(/^http/, "ws")));
const correlation = crypto.randomUUID();
socket.addEventListener("open", () => {
    socket.send(JSON.stringify({componentId: "greeting", parameters: {correlation}}));
});
socket.addEventListener("message", event => {
    const greeting = document.getElementById("greeting");
    if (event.data === "Hello " + correlation) {
        greeting.textContent = event.data;
        greeting.dataset.deliveries = String(Number(greeting.dataset.deliveries || 0) + 1);
    }
});
