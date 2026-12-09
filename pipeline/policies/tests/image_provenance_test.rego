package main

import rego.v1

# Production Deployment fixture.
# Both application and init-container images are configurable.
production_deployment(image, init_image) := {
    "kind": "Deployment",
    "metadata": {
        "name": "production-api",
        "namespace": "production"
    },
    "spec": {
        "template": {
            "spec": {
                "automountServiceAccountToken": false,
                "securityContext": {
                    "seccompProfile": {"type": "RuntimeDefault"}
                },
                "initContainers": [{
                    "name": "migration",
                    "image": init_image,
                    "securityContext": {
                        "runAsNonRoot": true,
                        "allowPrivilegeEscalation": false,
                        "capabilities": {"drop": ["ALL"]}
                    },
                    "resources": {
                        "requests": {"cpu": "250m", "memory": "256Mi"},
                        "limits": {"cpu": "1", "memory": "768Mi"}
                    }
                }],
                "containers": [{
                    "name": "payments-api",
                    "image": image,
                    "securityContext": {
                        "runAsNonRoot": true,
                        "allowPrivilegeEscalation": false,
                        "capabilities": {"drop": ["ALL"]}
                    },
                    "resources": {
                        "requests": {"cpu": "250m", "memory": "256Mi"},
                        "limits": {"cpu": "1", "memory": "768Mi"}
                    },
                    "startupProbe": {"httpGet": {"path": "/health", "port": 8080}},
                    "readinessProbe": {"httpGet": {"path": "/ready", "port": 8080}},
                    "livenessProbe": {"httpGet": {"path": "/live", "port": 8080}}
                }]
            }
        }
    }
}

test_production_ghcr_digest_image_passes if {
    deployment := production_deployment(
        "ghcr.io/novapay/payments-api@sha256:aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
        "ghcr.io/novapay/migration@sha256:bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb"
    )
    count(deny) == 0 with input as deployment
}

test_production_ecr_digest_image_passes if {
    deployment := production_deployment(
        "123456789012.dkr.ecr.ap-south-1.amazonaws.com/novapay/payments-api@sha256:aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
        "123456789012.dkr.ecr.ap-south-1.amazonaws.com/novapay/migration@sha256:bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb"
    )
    count(deny) == 0 with input as deployment
}

test_production_unapproved_registry_is_rejected if {
    deployment := production_deployment(
        "docker.io/example/payments-api@sha256:aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
        "ghcr.io/novapay/migration@sha256:bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb"
    )
    some message in deny with input as deployment
    contains(message, "unapproved registry")
}

test_production_mutable_image_tag_is_rejected if {
    deployment := production_deployment(
        "ghcr.io/novapay/payments-api:latest",
        "ghcr.io/novapay/migration@sha256:bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb"
    )
    some message in deny with input as deployment
    contains(message, "immutable sha256 image digest")
}

test_production_init_container_image_is_also_checked if {
    deployment := production_deployment(
        "ghcr.io/novapay/payments-api@sha256:aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
        "docker.io/example/migration:latest"
    )
    some message in deny with input as deployment
    contains(message, "unapproved registry")
}

test_demo_namespace_image_exemption_is_preserved if {
    deployment := production_deployment(
        "novapay/payments-api:local",
        "postgres:16-alpine"
    )
    demo_deployment := object.union(
        deployment,
        {"metadata": {"namespace": "novapay-demo"}}
    )
    count(deny) == 0 with input as demo_deployment
}
