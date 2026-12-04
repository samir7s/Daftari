-- HSQLDB schema used by HsqlStore.java
CREATE CACHED TABLE customers(id BIGINT PRIMARY KEY,name VARCHAR(120) NOT NULL,phone VARCHAR(60) NOT NULL,notes VARCHAR(1000) NOT NULL,archived INTEGER NOT NULL, CHECK(archived IN(0,1)));
CREATE CACHED TABLE ledger_entries(id BIGINT PRIMARY KEY,customer_id BIGINT NOT NULL,entry_kind VARCHAR(12) NOT NULL,amount BIGINT NOT NULL,txn_date VARCHAR(10) NOT NULL,due_date VARCHAR(10),description VARCHAR(1000) NOT NULL,reverses_id BIGINT, UNIQUE(reverses_id), FOREIGN KEY(customer_id) REFERENCES customers(id), FOREIGN KEY(reverses_id) REFERENCES ledger_entries(id), CHECK(entry_kind IN('DEBT','PAYMENT','REVERSAL')), CHECK(amount>0));
CREATE INDEX idx_entries_customer ON ledger_entries(customer_id,txn_date,id);
CREATE TABLE settings(setting_key VARCHAR(100) PRIMARY KEY,setting_value VARCHAR(1024) NOT NULL);
