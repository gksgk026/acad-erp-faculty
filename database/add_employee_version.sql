USE academic_erp;

ALTER TABLE employees
	ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
