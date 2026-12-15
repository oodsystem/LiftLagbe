\getenv auth_db_user AUTH_DATABASE_USERNAME
\getenv auth_db_password AUTH_DATABASE_PASSWORD
\getenv ride_db_user RIDE_DATABASE_USERNAME
\getenv ride_db_password RIDE_DATABASE_PASSWORD
\getenv sharing_db_user SHARING_DATABASE_USERNAME
\getenv sharing_db_password SHARING_DATABASE_PASSWORD
\getenv payment_db_user PAYMENT_DATABASE_USERNAME
\getenv payment_db_password PAYMENT_DATABASE_PASSWORD
\getenv notification_db_user NOTIFICATION_DATABASE_USERNAME
\getenv notification_db_password NOTIFICATION_DATABASE_PASSWORD

SELECT format('CREATE ROLE %I WITH LOGIN PASSWORD %L', :'auth_db_user', :'auth_db_password')
WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = :'auth_db_user')
\gexec
SELECT format('CREATE ROLE %I WITH LOGIN PASSWORD %L', :'ride_db_user', :'ride_db_password')
WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = :'ride_db_user')
\gexec
SELECT format('CREATE ROLE %I WITH LOGIN PASSWORD %L', :'sharing_db_user', :'sharing_db_password')
WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = :'sharing_db_user')
\gexec
SELECT format('CREATE ROLE %I WITH LOGIN PASSWORD %L', :'payment_db_user', :'payment_db_password')
WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = :'payment_db_user')
\gexec
SELECT format('CREATE ROLE %I WITH LOGIN PASSWORD %L', :'notification_db_user', :'notification_db_password')
WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = :'notification_db_user')
\gexec

SELECT format('CREATE DATABASE %I OWNER %I', 'liftlagbe_auth_db', :'auth_db_user')
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = 'liftlagbe_auth_db')
\gexec
SELECT format('CREATE DATABASE %I OWNER %I', 'liftlagbe_ride_db', :'ride_db_user')
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = 'liftlagbe_ride_db')
\gexec
SELECT format('CREATE DATABASE %I OWNER %I', 'liftlagbe_sharing_db', :'sharing_db_user')
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = 'liftlagbe_sharing_db')
\gexec
SELECT format('CREATE DATABASE %I OWNER %I', 'liftlagbe_payment_db', :'payment_db_user')
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = 'liftlagbe_payment_db')
\gexec
SELECT format('CREATE DATABASE %I OWNER %I', 'liftlagbe_notification_db', :'notification_db_user')
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = 'liftlagbe_notification_db')
\gexec

SELECT format('REVOKE CONNECT ON DATABASE %I FROM PUBLIC', 'liftlagbe_auth_db')
\gexec
SELECT format('GRANT CONNECT ON DATABASE %I TO %I', 'liftlagbe_auth_db', :'auth_db_user')
\gexec
SELECT format('REVOKE CONNECT ON DATABASE %I FROM PUBLIC', 'liftlagbe_ride_db')
\gexec
SELECT format('GRANT CONNECT ON DATABASE %I TO %I', 'liftlagbe_ride_db', :'ride_db_user')
\gexec
SELECT format('REVOKE CONNECT ON DATABASE %I FROM PUBLIC', 'liftlagbe_sharing_db')
\gexec
SELECT format('GRANT CONNECT ON DATABASE %I TO %I', 'liftlagbe_sharing_db', :'sharing_db_user')
\gexec
SELECT format('REVOKE CONNECT ON DATABASE %I FROM PUBLIC', 'liftlagbe_payment_db')
\gexec
SELECT format('GRANT CONNECT ON DATABASE %I TO %I', 'liftlagbe_payment_db', :'payment_db_user')
\gexec
SELECT format('REVOKE CONNECT ON DATABASE %I FROM PUBLIC', 'liftlagbe_notification_db')
\gexec
SELECT format('GRANT CONNECT ON DATABASE %I TO %I', 'liftlagbe_notification_db', :'notification_db_user')
\gexec
