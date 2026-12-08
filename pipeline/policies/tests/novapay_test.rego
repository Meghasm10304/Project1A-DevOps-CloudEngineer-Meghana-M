package main

import rego.v1

test_safe_deployment_passes if {
    safe := {
        "kind": "Deployment",
        "metadata": {"namespace": "novapay-demo"},
        "spec": {
            "template": {
                "spec": {
                    "automountServiceAccountToken": false,
                    "securityContext": {
                        "seccompProfile": {"type": "RuntimeDefault"}
                    },
                    "initContainers": [{
                        "name": "wait-for-postgres",
                        "image": "postgres:16-alpine",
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
                        "image": "novapay/payments-api:local",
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
    count(deny) == 0 with input as safe
}

test_privileged_container_is_rejected if {
    unsafe := {
        "kind": "Deployment",
        "metadata": {"namespace": "novapay-demo"},
        "spec": {
            "template": {
                "spec": {
                    "automountServiceAccountToken": false,
                    "securityContext": {
                        "seccompProfile": {"type": "RuntimeDefault"}
                    },
                    "containers": [{
                        "name": "unsafe-api",
                        "image": "novapay/payments-api:local",
                        "securityContext": {
                            "runAsNonRoot": true,
                            "allowPrivilegeEscalation": false,
                            "privileged": true,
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
    count(deny) > 0 with input as unsafe
}

test_missing_resource_limits_are_rejected if {
    unsafe := {
        "kind": "Deployment",
        "metadata": {"namespace": "novapay-demo"},
        "spec": {
            "template": {
                "spec": {
                    "automountServiceAccountToken": false,
                    "securityContext": {
                        "seccompProfile": {"type": "RuntimeDefault"}
                    },
                    "containers": [{
                        "name": "unlimited-api",
                        "image": "novapay/payments-api:local",
                        "securityContext": {
                            "runAsNonRoot": true,
                            "allowPrivilegeEscalation": false,
                            "capabilities": {"drop": ["ALL"]}
                        },
                        "startupProbe": {"httpGet": {"path": "/health", "port": 8080}},
                        "readinessProbe": {"httpGet": {"path": "/ready", "port": 8080}},
                        "livenessProbe": {"httpGet": {"path": "/live", "port": 8080}}
                    }]
                }
            }
        }
    }
    count(deny) > 0 with input as unsafe
}
