package main

import rego.v1

# Require explicit disabling of automatic ServiceAccount token mounting.
deny contains msg if {
    input.kind == "Deployment"
    pod := input.spec.template.spec
    object.get(pod, "automountServiceAccountToken", true) != false
    msg := "Pod must set automountServiceAccountToken: false"
}

# Prevent access to host networking, processes, and IPC.
deny contains msg if {
    input.kind == "Deployment"
    pod := input.spec.template.spec
    object.get(pod, "hostNetwork", false) == true
    msg := "Pod must not use hostNetwork"
}

deny contains msg if {
    input.kind == "Deployment"
    pod := input.spec.template.spec
    object.get(pod, "hostPID", false) == true
    msg := "Pod must not use hostPID"
}

deny contains msg if {
    input.kind == "Deployment"
    pod := input.spec.template.spec
    object.get(pod, "hostIPC", false) == true
    msg := "Pod must not use hostIPC"
}

# Prevent mounting paths from the Kubernetes node into the application.
deny contains msg if {
    input.kind == "Deployment"
    pod := input.spec.template.spec
    volume := object.get(pod, "volumes", [])[_]
    object.get(volume, "hostPath", null) != null
    msg := sprintf("Pod volume '%s' must not use hostPath", [volume.name])
}
