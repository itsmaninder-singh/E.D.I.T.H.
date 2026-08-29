ALTER TABLE wallets ADD COLUMN opening_balance NUMERIC(19,2) NOT NULL DEFAULT 0;

UPDATE wallets SET opening_balance = balance;