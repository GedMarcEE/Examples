#!/usr/bin/env python3
"""Check the application with a real broker and with an unavailable endpoint."""
import base64
import json
import os
import socket
import subprocess
import sys
import time
from pathlib import Path
from urllib.request import Request, urlopen

root = Path(__file__).resolve().parents[1]
log, *launch = sys.argv[1:]
runner = [sys.executable, root / 'tools/verify-web-app.py', root / 'core-vertx/browser/orders.mjs']
subprocess.run([*runner, log, *launch], check=True)
container = 'guiced-native-rabbitmq-' + os.environ['FIXTURE_ID']
port = subprocess.check_output(['docker', 'port', container, '15672/tcp'], text=True).strip()
credentials = ':'.join(os.environ[key] for key in ('FIXTURE_USER', 'FIXTURE_PASSWORD'))
authorization = 'Basic ' + base64.b64encode(credentials.encode()).decode()

def resources(kind):
    request = Request(f'http://{port}/api/{kind}', headers={'Authorization': authorization})
    with urlopen(request, timeout=3) as response:
        return json.load(response)

deadline = time.monotonic() + 10
while time.monotonic() < deadline:
    if not resources('connections') and not any(row['name'].startswith('__vertx_orders_')
            for kind in ('queues', 'exchanges') for row in resources(kind)):
        print('Broker has no order queues, exchanges, bindings or live connections.', flush=True)
        break
    time.sleep(0.2)
else:
    raise RuntimeError('Order resources still active after shutdown')

with socket.socket() as offline:
    offline.bind(('127.0.0.1', 0))
    env = dict(os.environ, FIXTURE_PORT=str(offline.getsockname()[1]), BROKER_UNAVAILABLE='true')
    subprocess.run([*runner, log + '.offline', *launch], env=env, check=True)
