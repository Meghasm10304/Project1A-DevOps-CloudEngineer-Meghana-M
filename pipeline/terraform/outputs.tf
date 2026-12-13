output "existing_ec2_instances" {
  description = "Read-only inventory of the existing NovaPay EC2 instances."
  value       = module.novapay_inventory.instances
}
