module "novapay_inventory" {
  source = "./modules/novapay"

  instance_ids = var.instance_ids
}
