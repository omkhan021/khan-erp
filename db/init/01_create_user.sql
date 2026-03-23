-- ============================================================
-- 01_create_user.sql
-- Oracle 19c / XE 21c Database Initialization Script
-- Run as SYSDBA inside the XEPDB1 pluggable database
-- ============================================================
-- This script is executed once by the gvenzl/oracle-xe container
-- on first startup via /container-entrypoint-initdb.d/
-- ============================================================

-- Switch into the pluggable database
ALTER SESSION SET CONTAINER = XEPDB1;

-- ============================================================
-- 1. Application runtime user  (used by Spring Boot / Flyway)
-- ============================================================
-- Drop if re-running in development (ignore ORA-01918 if not exists)
DECLARE
    v_count NUMBER;
BEGIN
    SELECT COUNT(*) INTO v_count
    FROM   dba_users
    WHERE  username = 'ERP_USER';
    IF v_count > 0 THEN
        EXECUTE IMMEDIATE 'DROP USER erp_user CASCADE';
    END IF;
END;
/

CREATE USER erp_user
    IDENTIFIED BY "erp_password"
    DEFAULT   TABLESPACE USERS
    TEMPORARY TABLESPACE TEMP
    QUOTA UNLIMITED ON USERS
    PROFILE DEFAULT;

-- Minimum privileges to run the application
GRANT CREATE SESSION     TO erp_user;
GRANT CREATE TABLE       TO erp_user;
GRANT CREATE SEQUENCE    TO erp_user;
GRANT CREATE PROCEDURE   TO erp_user;
GRANT CREATE TRIGGER     TO erp_user;
GRANT CREATE VIEW        TO erp_user;
GRANT CREATE SYNONYM     TO erp_user;
GRANT CREATE TYPE        TO erp_user;
GRANT CREATE JOB         TO erp_user;   -- for DBMS_SCHEDULER recurring journals
GRANT EXECUTE ON DBMS_CRYPTO   TO erp_user;
GRANT EXECUTE ON DBMS_LOB      TO erp_user;
GRANT EXECUTE ON DBMS_OUTPUT   TO erp_user;
GRANT EXECUTE ON DBMS_SESSION  TO erp_user;

-- ============================================================
-- 2. ERP Schema owner  (tables live here; erp_user gets synonyms)
-- ============================================================
DECLARE
    v_count NUMBER;
BEGIN
    SELECT COUNT(*) INTO v_count
    FROM   dba_users
    WHERE  username = 'ERP';
    IF v_count > 0 THEN
        EXECUTE IMMEDIATE 'DROP USER ERP CASCADE';
    END IF;
END;
/

CREATE USER ERP
    IDENTIFIED BY "erp_schema_password"
    DEFAULT   TABLESPACE USERS
    TEMPORARY TABLESPACE TEMP
    QUOTA UNLIMITED ON USERS
    PROFILE DEFAULT;

-- Schema owner needs full DDL privileges
GRANT CREATE SESSION     TO ERP;
GRANT CREATE TABLE       TO ERP;
GRANT CREATE SEQUENCE    TO ERP;
GRANT CREATE PROCEDURE   TO ERP;
GRANT CREATE TRIGGER     TO ERP;
GRANT CREATE VIEW        TO ERP;
GRANT CREATE SYNONYM     TO ERP;
GRANT CREATE TYPE        TO ERP;
GRANT CREATE JOB         TO ERP;
GRANT EXECUTE ON DBMS_CRYPTO  TO ERP;
GRANT EXECUTE ON DBMS_LOB     TO ERP;
GRANT EXECUTE ON DBMS_SESSION TO ERP;

-- ============================================================
-- 3. Grant erp_user access to ERP schema objects
--    (Flyway runs as erp_user but migrates into ERP schema)
-- ============================================================

-- Allow erp_user to create objects *in* the ERP schema
GRANT CREATE ANY TABLE       TO erp_user;
GRANT CREATE ANY SEQUENCE    TO erp_user;
GRANT CREATE ANY TRIGGER     TO erp_user;
GRANT CREATE ANY PROCEDURE   TO erp_user;
GRANT CREATE ANY VIEW        TO erp_user;
GRANT CREATE ANY INDEX       TO erp_user;
GRANT CREATE ANY TYPE        TO erp_user;
GRANT DROP   ANY TABLE       TO erp_user;
GRANT DROP   ANY SEQUENCE    TO erp_user;
GRANT DROP   ANY TRIGGER     TO erp_user;
GRANT DROP   ANY PROCEDURE   TO erp_user;
GRANT DROP   ANY VIEW        TO erp_user;
GRANT DROP   ANY INDEX       TO erp_user;
GRANT ALTER  ANY TABLE       TO erp_user;
GRANT ALTER  ANY SEQUENCE    TO erp_user;
GRANT ALTER  ANY TRIGGER     TO erp_user;
GRANT COMMENT ANY TABLE      TO erp_user;

-- DML privileges on ERP schema
GRANT SELECT  ANY TABLE  TO erp_user;
GRANT INSERT  ANY TABLE  TO erp_user;
GRANT UPDATE  ANY TABLE  TO erp_user;
GRANT DELETE  ANY TABLE  TO erp_user;
GRANT EXECUTE ANY PROCEDURE TO erp_user;

-- ============================================================
-- 4. Flyway schema history table privilege
-- ============================================================
-- Flyway needs to create its history table in the ERP schema
GRANT SELECT  ON SYS.DBA_OBJECTS TO erp_user;
GRANT SELECT  ON SYS.DBA_TABLES  TO erp_user;

-- ============================================================
-- 5. Read-only reporting user (optional; for BI tools)
-- ============================================================
DECLARE
    v_count NUMBER;
BEGIN
    SELECT COUNT(*) INTO v_count
    FROM   dba_users
    WHERE  username = 'ERP_READONLY';
    IF v_count = 0 THEN
        EXECUTE IMMEDIATE
            'CREATE USER erp_readonly
             IDENTIFIED BY "readonly_password"
             DEFAULT TABLESPACE USERS
             TEMPORARY TABLESPACE TEMP
             PROFILE DEFAULT';
        EXECUTE IMMEDIATE 'GRANT CREATE SESSION TO erp_readonly';
        EXECUTE IMMEDIATE 'GRANT SELECT ANY TABLE TO erp_readonly';
    END IF;
END;
/

-- ============================================================
-- 6. System parameters tuning (XE 21c defaults may need tweaks)
-- ============================================================
-- Increase open cursors for connection pools
ALTER SYSTEM SET open_cursors = 1000 SCOPE = BOTH;

-- Session-level NLS settings (Flyway scripts use standard date literals)
ALTER SYSTEM SET nls_date_format     = 'YYYY-MM-DD'         SCOPE = BOTH;
ALTER SYSTEM SET nls_timestamp_format= 'YYYY-MM-DD HH24:MI:SS.FF' SCOPE = BOTH;

COMMIT;

-- ============================================================
-- Verification (logged to container startup output)
-- ============================================================
SELECT username, account_status, default_tablespace
FROM   dba_users
WHERE  username IN ('ERP_USER','ERP','ERP_READONLY')
ORDER BY username;
