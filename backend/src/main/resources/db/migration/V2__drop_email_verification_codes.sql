-- Registration no longer uses email verification codes.
-- These rows contain only expiring password hashes for one-time codes.
DROP TABLE IF EXISTS email_verification_codes;
