# Prepare le lac de donnees local : bucket S3, fichiers, base et tables Athena.
# A relancer apres chaque "docker compose stop" (MiniStack garde tout en memoire).
$env:AWS_ACCESS_KEY_ID = "test"
$env:AWS_SECRET_ACCESS_KEY = "test"
$env:AWS_DEFAULT_REGION = "us-east-1"
$env:AWS_PAGER = ""
$e = "http://localhost:4566"

Write-Host "1/5 Creation du bucket catalog-lake"
aws --endpoint-url $e s3 mb s3://catalog-lake

Write-Host "2/5 Envoi des evenements (couche bronze)"
aws --endpoint-url $e s3 sync donnees/evenements s3://catalog-lake/bronze/catalogue/ --only-show-errors

Write-Host "3/5 Envoi des vendeurs (donnees de reference)"
aws --endpoint-url $e s3 sync donnees/vendeurs s3://catalog-lake/ref/vendeurs/ --only-show-errors

Write-Host "4/5 Creation de la base lake dans le catalogue Glue"
aws --endpoint-url $e glue create-database --database-input Name=lake

Write-Host "5/5 Creation des tables evenement et vendeur"
.\sql.ps1 sql/00-creer-table-evenement.sql
.\sql.ps1 sql/01-creer-table-vendeur.sql
Write-Host "Termine. Essaie : .\sql.ps1 corrections/ex1.sql"
