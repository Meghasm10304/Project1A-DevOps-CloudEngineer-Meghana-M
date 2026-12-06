package main

import rego.v1

# Convert CPU quantities to millicores.
cpu_millicores(value) := result if {
    is_number(value)
    result := value * 1000
} else := result if {
    is_string(value)
    endswith(value, "m")
    amount := to_number(trim_suffix(value, "m"))
    result := amount
} else := result if {
    is_string(value)
    not endswith(value, "m")
    amount := to_number(value)
    result := amount * 1000
}

# Convert memory quantities to bytes.
memory_bytes(value) := result if {
    is_number(value)
    result := value
} else := result if {
    is_string(value)
    endswith(value, "Ki")
    amount := to_number(trim_suffix(value, "Ki"))
    result := amount * 1024
} else := result if {
    is_string(value)
    endswith(value, "Mi")
    amount := to_number(trim_suffix(value, "Mi"))
    result := amount * 1048576
} else := result if {
    is_string(value)
    endswith(value, "Gi")
    amount := to_number(trim_suffix(value, "Gi"))
    result := amount * 1073741824
} else := result if {
    is_string(value)
    endswith(value, "Ti")
    amount := to_number(trim_suffix(value, "Ti"))
    result := amount * 1099511627776
} else := result if {
    is_string(value)
    endswith(value, "K")
    amount := to_number(trim_suffix(value, "K"))
    result := amount * 1000
} else := result if {
    is_string(value)
    endswith(value, "M")
    amount := to_number(trim_suffix(value, "M"))
    result := amount * 1000000
} else := result if {
    is_string(value)
    endswith(value, "G")
    amount := to_number(trim_suffix(value, "G"))
    result := amount * 1000000000
} else := result if {
    is_string(value)
    endswith(value, "T")
    amount := to_number(trim_suffix(value, "T"))
    result := amount * 1000000000000
} else := result if {
    is_string(value)
    not regex.match(`[A-Za-z]`, value)
    result := to_number(value)
}

# CPU request must be at least 250 millicores.
deny contains msg if {
    input.kind == "Deployment"
    container := all_containers[_]
    requests := object.get(object.get(container, "resources", {}), "requests", {})
    cpu := object.get(requests, "cpu", null)
    is_number(cpu_millicores(cpu))
    cpu_millicores(cpu) < 250
    msg := sprintf("Container '%s' CPU request must be at least 250m", [container.name])
}

# CPU limit must not exceed one core.
deny contains msg if {
    input.kind == "Deployment"
    container := all_containers[_]
    limits := object.get(object.get(container, "resources", {}), "limits", {})
    cpu := object.get(limits, "cpu", null)
    is_number(cpu_millicores(cpu))
    cpu_millicores(cpu) > 1000
    msg := sprintf("Container '%s' CPU limit must not exceed 1 core", [container.name])
}

# Memory request must be at least 256 MiB.
deny contains msg if {
    input.kind == "Deployment"
    container := all_containers[_]
    requests := object.get(object.get(container, "resources", {}), "requests", {})
    memory := object.get(requests, "memory", null)
    is_number(memory_bytes(memory))
    memory_bytes(memory) < 268435456
    msg := sprintf("Container '%s' memory request must be at least 256Mi", [container.name])
}

# Memory limit must not exceed 768 MiB.
deny contains msg if {
    input.kind == "Deployment"
    container := all_containers[_]
    limits := object.get(object.get(container, "resources", {}), "limits", {})
    memory := object.get(limits, "memory", null)
    is_number(memory_bytes(memory))
    memory_bytes(memory) > 805306368
    msg := sprintf("Container '%s' memory limit must not exceed 768Mi", [container.name])
}

# Reject quantities that the policy cannot safely parse.
deny contains msg if {
    input.kind == "Deployment"
    container := all_containers[_]
    requests := object.get(object.get(container, "resources", {}), "requests", {})
    cpu := object.get(requests, "cpu", null)
    not is_number(cpu_millicores(cpu))
    msg := sprintf("Container '%s' has an unsupported or invalid CPU request quantity", [container.name])
}

deny contains msg if {
    input.kind == "Deployment"
    container := all_containers[_]
    limits := object.get(object.get(container, "resources", {}), "limits", {})
    cpu := object.get(limits, "cpu", null)
    not is_number(cpu_millicores(cpu))
    msg := sprintf("Container '%s' has an unsupported or invalid CPU limit quantity", [container.name])
}

deny contains msg if {
    input.kind == "Deployment"
    container := all_containers[_]
    requests := object.get(object.get(container, "resources", {}), "requests", {})
    memory := object.get(requests, "memory", null)
    not is_number(memory_bytes(memory))
    msg := sprintf("Container '%s' has an unsupported or invalid memory request quantity", [container.name])
}

deny contains msg if {
    input.kind == "Deployment"
    container := all_containers[_]
    limits := object.get(object.get(container, "resources", {}), "limits", {})
    memory := object.get(limits, "memory", null)
    not is_number(memory_bytes(memory))
    msg := sprintf("Container '%s' has an unsupported or invalid memory limit quantity", [container.name])
}
