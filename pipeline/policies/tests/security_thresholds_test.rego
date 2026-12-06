package main

import rego.v1

valid_deployment := {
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

valid_container := valid_deployment.spec.template.spec.containers[0]

deployment_with_container(container) := {
    "kind": "Deployment",
    "metadata": {"namespace": "novapay-demo"},
    "spec": {
        "template": {
            "spec": {
                "automountServiceAccountToken": false,
                "securityContext": {
                    "seccompProfile": {"type": "RuntimeDefault"}
                },
                "containers": [container]
            }
        }
    }
}

test_low_cpu_request_rejected if {
    container := object.union(valid_container, {
        "resources": {
            "requests": {"cpu": "100m", "memory": "256Mi"},
            "limits": {"cpu": "1", "memory": "768Mi"}
        }
    })
    count(deny) > 0 with input as deployment_with_container(container)
}

test_low_memory_request_rejected if {
    container := object.union(valid_container, {
        "resources": {
            "requests": {"cpu": "250m", "memory": "128Mi"},
            "limits": {"cpu": "1", "memory": "768Mi"}
        }
    })
    count(deny) > 0 with input as deployment_with_container(container)
}

test_excessive_cpu_limit_rejected if {
    container := object.union(valid_container, {
        "resources": {
            "requests": {"cpu": "250m", "memory": "256Mi"},
            "limits": {"cpu": "2", "memory": "768Mi"}
        }
    })
    count(deny) > 0 with input as deployment_with_container(container)
}

test_excessive_memory_limit_rejected if {
    container := object.union(valid_container, {
        "resources": {
            "requests": {"cpu": "250m", "memory": "256Mi"},
            "limits": {"cpu": "1", "memory": "1Gi"}
        }
    })
    count(deny) > 0 with input as deployment_with_container(container)
}

test_host_network_rejected if {
    count(deny) > 0
        with input as valid_deployment
        with input.spec.template.spec.hostNetwork as true
}

test_host_path_volume_rejected if {
    count(deny) > 0
        with input as valid_deployment
        with input.spec.template.spec.volumes as [{
            "name": "host-data",
            "hostPath": {"path": "/"}
        }]
}

test_service_account_token_mount_rejected if {
    count(deny) > 0
        with input as valid_deployment
        with input.spec.template.spec.automountServiceAccountToken as true
}

test_privileged_init_container_rejected if {
    unsafe_init := object.union(valid_container, {
        "name": "unsafe-init",
        "securityContext": {
            "runAsNonRoot": true,
            "allowPrivilegeEscalation": false,
            "privileged": true,
            "capabilities": {"drop": ["ALL"]}
        }
    })

    count(deny) > 0
        with input as valid_deployment
        with input.spec.template.spec.initContainers as [unsafe_init]
}

test_low_cpu_init_container_rejected if {
    unsafe_init := object.union(valid_container, {
        "name": "low-cpu-init",
        "resources": {
            "requests": {"cpu": "100m", "memory": "256Mi"},
            "limits": {"cpu": "1", "memory": "768Mi"}
        }
    })

    count(deny) > 0
        with input as valid_deployment
        with input.spec.template.spec.initContainers as [unsafe_init]
}
