import json
import os
import ssl
import urllib.error
import urllib.request
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

DRY_RUN = os.getenv("DRY_RUN", "true").lower() == "true"
TOKEN = os.getenv("WEBHOOK_TOKEN", "").strip()
API_SERVER = "https://kubernetes.default.svc"
NAMESPACE = "novapay-demo"
VIRTUAL_SERVICE = "novapay-routing"

ALLOWED_ALERTS = {
    "NovaPayDemoHigh5xxRate",
    "NovaPayDemoNoReadyReplicas",
    "NovaPayDemoPodCrashLooping",
}

def kube_request(method, path, payload=None):
    token_path = "/var/run/secrets/kubernetes.io/serviceaccount/token"
    ca_path = "/var/run/secrets/kubernetes.io/serviceaccount/ca.crt"

    with open(token_path, "r") as f:
        token = f.read().strip()

    data = None if payload is None else json.dumps(payload).encode()
    request = urllib.request.Request(
        API_SERVER + path,
        data=data,
        headers={
            "Authorization": f"Bearer {token}",
            "Content-Type": "application/merge-patch+json",
        },
        method=method,
    )
    context = ssl.create_default_context(cafile=ca_path)

    with urllib.request.urlopen(request, context=context, timeout=10) as response:
        body = response.read()
        return response.status, json.loads(body) if body else {}

def blue_is_healthy():
    path = (
        f"/apis/apps/v1/namespaces/{NAMESPACE}"
        "/deployments/novapay-blue"
    )
    _, deployment = kube_request("GET", path)
    available = deployment.get("status", {}).get("availableReplicas", 0)
    print(f"Blue available replicas: {available}", flush=True)
    return available >= 1

def is_qualifying_green_or_global_alert(alert):
    labels = alert.get("labels", {})
    name = labels.get("alertname")

    if (
        alert.get("status") != "firing"
        or labels.get("service") != "novapay"
        or labels.get("severity") != "critical"
        or labels.get("category") != "A"
        or name not in ALLOWED_ALERTS
    ):
        return False

    if name == "NovaPayDemoNoReadyReplicas":
        return labels.get("deployment") == "novapay-green"

    if name == "NovaPayDemoPodCrashLooping":
        return labels.get("pod", "").startswith("novapay-green-")

    # The high-5xx alert is global; Blue health is checked separately.
    return name == "NovaPayDemoHigh5xxRate"

def rollback_to_blue():
    if not blue_is_healthy():
        raise RuntimeError("Blue has no available replicas; rollback blocked.")

    if DRY_RUN:
        print(
            "DRY RUN: Blue is healthy. Would patch "
            "novapay-routing to Blue=100%, Green=0%.",
            flush=True,
        )
        return

    patch = {
        "spec": {
            "http": [{
                "route": [
                    {
                        "destination": {
                            "host": "novapay.novapay-demo.svc.cluster.local",
                            "port": {"number": 8080},
                            "subset": "blue",
                        },
                        "weight": 100,
                    },
                    {
                        "destination": {
                            "host": "novapay.novapay-demo.svc.cluster.local",
                            "port": {"number": 8080},
                            "subset": "green",
                        },
                        "weight": 0,
                    },
                ]
            }]
        }
    }

    path = (
        f"/apis/networking.istio.io/v1/namespaces/{NAMESPACE}"
        f"/virtualservices/{VIRTUAL_SERVICE}"
    )
    status, _ = kube_request("PATCH", path, patch)
    print(f"Rollback API response: HTTP {status}", flush=True)
    print("ROLLBACK APPLIED: Blue=100%, Green=0%.", flush=True)

class Handler(BaseHTTPRequestHandler):
    def send_json(self, status, body):
        payload = json.dumps(body).encode()
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(payload)))
        self.end_headers()
        self.wfile.write(payload)

    def do_GET(self):
        if self.path == "/health":
            return self.send_json(200, {"status": "ok"})
        return self.send_json(404, {"error": "not found"})

    def do_POST(self):
        if self.path != "/alerts":
            return self.send_json(404, {"error": "not found"})

        if not TOKEN or self.headers.get("Authorization") != f"Bearer {TOKEN}":
            return self.send_json(401, {"error": "unauthorized"})

        try:
            length = int(self.headers.get("Content-Length", "0"))
            if length <= 0 or length > 1_000_000:
                return self.send_json(400, {"error": "invalid payload size"})

            payload = json.loads(self.rfile.read(length))
            alerts = payload.get("alerts", [])
            qualifying = [
                alert for alert in alerts
                if is_qualifying_green_or_global_alert(alert)
            ]

            if not qualifying:
                print("No qualifying alert; ignored.", flush=True)
                return self.send_json(200, {"result": "ignored"})

            names = [a["labels"]["alertname"] for a in qualifying]
            print(f"Qualifying alerts: {names}", flush=True)

            rollback_to_blue()
            return self.send_json(
                200,
                {
                    "result": "dry-run" if DRY_RUN else "rollback-applied",
                    "alerts": names,
                },
            )

        except urllib.error.HTTPError as exc:
            print(f"Kubernetes API error: HTTP {exc.code}", flush=True)
            return self.send_json(502, {"error": "Kubernetes API request failed"})
        except Exception as exc:
            print(f"Controller error: {exc}", flush=True)
            return self.send_json(500, {"error": str(exc)})

    def log_message(self, fmt, *args):
        print(fmt % args, flush=True)

print(f"NovaPay rollback controller starting. DRY_RUN={DRY_RUN}", flush=True)
ThreadingHTTPServer(("0.0.0.0", 8080), Handler).serve_forever()
