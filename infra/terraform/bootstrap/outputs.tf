output "state_bucket_name" {
  value = aws_s3_bucket.terraform_state.bucket
}

output "backend_config_snippet" {
  description = "Cole isto no bloco `backend \"s3\"` de platform/ e iot-rules/."
  value       = <<-EOT
    bucket       = "${aws_s3_bucket.terraform_state.bucket}"
    region       = "${var.aws_region}"
    use_lockfile = true
    encrypt      = true
  EOT
}
