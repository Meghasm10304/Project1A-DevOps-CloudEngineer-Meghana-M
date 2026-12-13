variable "instance_ids" {
  description = "Existing EC2 instance IDs to look up."
  type        = set(string)
}
