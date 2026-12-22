CREATE EXTERNAL TABLE IF NOT EXISTS evenement (
  eventId string,
  type string,
  aggregateId string,
  occurredAt string,
  data struct<nom:string,categorie:string,vendeur:string,couleur:string>
)
PARTITIONED BY (dt string)
ROW FORMAT SERDE 'org.openx.data.jsonserde.JsonSerDe'
LOCATION 's3://catalog-lake/bronze/catalogue/'
