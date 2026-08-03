# No real S3/DynamoDB remote-state backend exists for this project — state
# would default to local (terraform.tfstate on disk), which is fine for a
# single reviewer but not for a real team. Uncomment and fill in once an
# actual S3 bucket + DynamoDB lock table exist:
#
# terraform {
#   backend "s3" {
#     bucket         = "gurukul-terraform-state"
#     key            = "dev/terraform.tfstate"
#     region         = "ap-south-1"
#     dynamodb_table = "gurukul-terraform-locks"
#     encrypt        = true
#   }
# }
