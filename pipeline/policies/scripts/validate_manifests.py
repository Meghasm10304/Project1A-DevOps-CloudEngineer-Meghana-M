import argparse
import json
from pathlib import Path

import yaml


ROOT = Path(__file__).resolve().parents[3]

MANIFESTS = [
    ROOT / "k8s/novapay/novapay-blue.yaml",
    ROOT / "k8s/novapay/novapay-green.yaml",
]


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--output-dir", required=True)
    args = parser.parse_args()

    output_dir = Path(args.output_dir)
    output_dir.mkdir(parents=True, exist_ok=True)

    for manifest in MANIFESTS:
        documents = list(yaml.safe_load_all(manifest.read_text()))
        deployments = [
            doc for doc in documents
            if isinstance(doc, dict) and doc.get("kind") == "Deployment"
        ]

        if len(deployments) != 1:
            raise SystemExit(
                f"Expected exactly one Deployment in {manifest}"
            )

        deployment = deployments[0]
        name = deployment["metadata"]["name"]
        output = output_dir / f"{name}.json"

        output.write_text(json.dumps(deployment, indent=2))
        print(f"Prepared OPA input: {manifest.name} -> {output}")


if __name__ == "__main__":
    main()
