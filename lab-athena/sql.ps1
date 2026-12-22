# Usage : .\sql.ps1 chemin/vers/requete.sql
param([Parameter(Mandatory = $true)][string]$Fichier)

$env:AWS_ACCESS_KEY_ID = "test"
$env:AWS_SECRET_ACCESS_KEY = "test"
$env:AWS_DEFAULT_REGION = "us-east-1"
$env:AWS_PAGER = ""
$e = "http://localhost:4566"

$id = aws --endpoint-url $e athena start-query-execution `
    --query-string "file://$Fichier" `
    --query-execution-context Database=lake `
    --result-configuration OutputLocation=s3://catalog-lake/resultats/ `
    --query QueryExecutionId --output text

do {
    Start-Sleep -Milliseconds 500
    $etat = aws --endpoint-url $e athena get-query-execution `
        --query-execution-id $id --query QueryExecution.Status.State --output text
} while ($etat -eq "RUNNING" -or $etat -eq "QUEUED")

if ($etat -ne "SUCCEEDED") {
    Write-Host "Requete en echec ($etat) :" -ForegroundColor Red
    aws --endpoint-url $e athena get-query-execution `
        --query-execution-id $id --query QueryExecution.Status.StateChangeReason --output text
    exit 1
}

aws --endpoint-url $e athena get-query-results --query-execution-id $id `
    --query "ResultSet.Rows[*].Data[*].VarCharValue" --output text
