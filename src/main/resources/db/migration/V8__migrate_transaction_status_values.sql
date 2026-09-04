UPDATE transactions SET status = 'CREATED' WHERE status = 'PENDING';
UPDATE transactions SET status = 'SETTLING' WHERE status = 'PROCESSING';
UPDATE transactions SET status = 'SUCCESS' WHERE status = 'COMPLETED';
