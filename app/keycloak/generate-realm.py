import json
import os
from pathlib import Path


APP_DIR = Path(__file__).resolve().parent.parent
TEMPLATE = APP_DIR / "keycloak" / "novapay-realm.json"
OUTPUT_DIR = APP_DIR / "keycloak-runtime"
OUTPUT = OUTPUT_DIR / "novapay-realm.json"
PLACEHOLDER = "__NOVAPAY_DAST_CLIENT_SECRET__"


def load_env_file(path):
    values = {}
    if not path.exists():
        return values

    for line in path.read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, value = line.split("=", 1)
        values[key.strip()] = value.strip().strip('"').strip("'")
    return values


def main():
    file_env = load_env_file(APP_DIR / ".env")
    secret = os.environ.get("NOVAPAY_DAST_CLIENT_SECRET")
    if not secret:
        secret = file_env.get("NOVAPAY_DAST_CLIENT_SECRET")

    if not secret or secret == PLACEHOLDER:
        raise SystemExit(
            "ERROR: Set NOVAPAY_DAST_CLIENT_SECRET in the environment or app/.env."
        )

    realm = json.loads(TEMPLATE.read_text(encoding="utf-8"))
    clients = [
        client for client in realm.get("clients", [])
        if client.get("clientId") == "novapay-dast"
    ]

    if len(clients) != 1:
        raise SystemExit(
            "ERROR: Expected exactly one novapay-dast client in the realm template."
        )

    if clients[0].get("secret") != PLACEHOLDER:
        raise SystemExit(
            "ERROR: Realm template must contain the expected secret placeholder."
        )

    clients[0]["secret"] = secret

    OUTPUT_DIR.mkdir(parents=True, exist_ok=True)
    OUTPUT.write_text(
        json.dumps(realm, indent=2) + "\n",
        encoding="utf-8"
    )
    try:
        OUTPUT.chmod(0o600)
    except OSError:
        pass

    print("PASS: Runtime Keycloak realm generated.")
    print("The client secret was not displayed.")


if __name__ == "__main__":
    main()
