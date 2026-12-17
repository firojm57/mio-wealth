-- Test-only: a release whose tenant script fails half way; Flyway must roll the whole script back.
CREATE TABLE should_not_exist (id INT);
SELECT * FROM no_such_table;
