output "instances" {
  description = "Read-only details of existing EC2 instances."

  value = {
    for id, instance in data.aws_instance.existing : id => {
      instance_id         = instance.id
      instance_type       = instance.instance_type
      availability_zone   = instance.availability_zone
      private_ip          = instance.private_ip
      public_ip           = instance.public_ip
      key_name            = instance.key_name
      subnet_id           = instance.subnet_id
      vpc_security_groups = instance.vpc_security_group_ids
    }
  }
}
