CREATE EXTERNAL TABLE IF NOT EXISTS vendeur (
  id string,
  nom string,
  pays string
)
ROW FORMAT DELIMITED FIELDS TERMINATED BY ','
STORED AS TEXTFILE
LOCATION 's3://catalog-lake/ref/vendeurs/'
TBLPROPERTIES ('skip.header.line.count'='1')
