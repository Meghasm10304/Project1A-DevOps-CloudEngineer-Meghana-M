data "aws_instance" "existing" {
  for_each    = var.instance_ids
  instance_id = each.value
}
