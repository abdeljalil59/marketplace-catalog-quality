SELECT eventId, type, aggregateId
FROM (
  SELECT eventId, type, aggregateId,
         ROW_NUMBER() OVER (PARTITION BY eventId ORDER BY occurredAt) AS rang
  FROM evenement
) t
WHERE rang = 1
