variable "aws_region" {
  description = "AWS region containing the existing NovaPay EC2 instances."
  type        = string
  default     = "ap-south-1"
}

variable "instance_ids" {
  description = "Existing EC2 instance IDs to inventory. No instances are created."
  type        = set(string)

  default = [
    "i-0843a7c9acdf436b9",
    "i-0d0072134c4669715"
  ]
}
