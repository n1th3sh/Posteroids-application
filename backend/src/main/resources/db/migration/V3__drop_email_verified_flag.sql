-- Registration no longer uses email ownership verification.
ALTER TABLE app_users DROP COLUMN IF EXISTS email_verified;
