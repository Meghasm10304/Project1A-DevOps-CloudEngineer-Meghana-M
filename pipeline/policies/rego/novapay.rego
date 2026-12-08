package main

import rego.v1

is_deployment if {
    input.kind == "Deployment"
}

is_demo if {
    input.metadata.namespace == "novapay-demo"
}

# Include application containers and init containers in policy evaluation.
all_containers contains c if {
    is_deployment
    c := object.get(input.spec.template.spec, "containers", [])[_]
}

all_containers contains c if {
    is_deployment
    c := object.get(input.spec.template.spec, "initContainers", [])[_]
}

# Gate 1: Container security
deny contains msg if {
    is_deployment
    c := all_containers[_]
    sc := object.get(c, "securityContext", {})
    object.get(sc, "runAsNonRoot", false) != true
    msg := sprintf("Container '%s' must set securityContext.runAsNonRoot: true", [c.name])
}

deny contains msg if {
    is_deployment
    c := all_containers[_]
    sc := object.get(c, "securityContext", {})
    object.get(sc, "allowPrivilegeEscalation", true) != false
    msg := sprintf("Container '%s' must set allowPrivilegeEscalation: false", [c.name])
}

deny contains msg if {
    is_deployment
    c := all_containers[_]
    sc := object.get(c, "securityContext", {})
    object.get(sc, "privileged", false) == true
    msg := sprintf("Container '%s' must not run in privileged mode", [c.name])
}

deny contains msg if {
    is_deployment
    c := all_containers[_]
    sc := object.get(c, "securityContext", {})
    capabilities := object.get(sc, "capabilities", {})
    drops := object.get(capabilities, "drop", [])
    not "ALL" in drops
    msg := sprintf("Container '%s' must drop ALL Linux capabilities", [c.name])
}

deny contains msg if {
    is_deployment
    pod_sc := object.get(input.spec.template.spec, "securityContext", {})
    seccomp := object.get(pod_sc, "seccompProfile", {})
    object.get(seccomp, "type", "") != "RuntimeDefault"
    msg := "Pod must use seccompProfile.type: RuntimeDefault"
}

# Gate 2: Resource controls and health probes
deny contains msg if {
    is_deployment
    c := all_containers[_]
    resources := object.get(c, "resources", {})
    requests := object.get(resources, "requests", {})
    not requests.cpu
    msg := sprintf("Container '%s' must define a CPU request", [c.name])
}

deny contains msg if {
    is_deployment
    c := all_containers[_]
    resources := object.get(c, "resources", {})
    requests := object.get(resources, "requests", {})
    not requests.memory
    msg := sprintf("Container '%s' must define a memory request", [c.name])
}

deny contains msg if {
    is_deployment
    c := all_containers[_]
    resources := object.get(c, "resources", {})
    limits := object.get(resources, "limits", {})
    not limits.cpu
    msg := sprintf("Container '%s' must define a CPU limit", [c.name])
}

deny contains msg if {
    is_deployment
    c := all_containers[_]
    resources := object.get(c, "resources", {})
    limits := object.get(resources, "limits", {})
    not limits.memory
    msg := sprintf("Container '%s' must define a memory limit", [c.name])
}

deny contains msg if {
    is_deployment
    c := object.get(input.spec.template.spec, "containers", [])[_]
    not c.startupProbe
    msg := sprintf("Container '%s' must define a startup probe", [c.name])
}

deny contains msg if {
    is_deployment
    c := object.get(input.spec.template.spec, "containers", [])[_]
    not c.readinessProbe
    msg := sprintf("Container '%s' must define a readiness probe", [c.name])
}

deny contains msg if {
    is_deployment
    c := object.get(input.spec.template.spec, "containers", [])[_]
    not c.livenessProbe
    msg := sprintf("Container '%s' must define a liveness probe", [c.name])
}

# Gate 3: Image source and immutability
deny contains msg if {
    is_deployment
    not is_demo
    c := all_containers[_]
    image := c.image
    not startswith(image, "ghcr.io/")
    not regex.match(`^[0-9]+\.dkr\.ecr\.[a-z0-9-]+\.amazonaws\.com/`, image)
    msg := sprintf("Container '%s' uses an image from an unapproved registry", [c.name])
}

deny contains msg if {
    is_deployment
    not is_demo
    c := all_containers[_]
    not contains(c.image, "@sha256:")
    msg := sprintf("Production container '%s' must use an immutable sha256 image digest", [c.name])
}
