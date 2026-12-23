-- Migrates authentication from Firebase Auth to AWS Cognito: the users/movers
-- rows previously stored the Firebase ID token's "uid" in firebase_uid; this
-- column now stores the Cognito ID token's "sub" claim instead, so it is
-- renamed to reflect that. PostgreSQL's RENAME COLUMN/INDEX preserve data,
-- constraints, and the NOT NULL/uniqueness guarantees already in place - no
-- backfill is required.

ALTER TABLE users  RENAME COLUMN firebase_uid TO cognito_sub;
ALTER TABLE movers RENAME COLUMN firebase_uid TO cognito_sub;

ALTER INDEX idx_users_firebase_uid         RENAME TO idx_users_cognito_sub;
ALTER INDEX idx_movers_firebase_uid        RENAME TO idx_movers_cognito_sub;
ALTER INDEX idx_users_firebase_uid_active  RENAME TO idx_users_cognito_sub_active;
ALTER INDEX idx_movers_firebase_uid_active RENAME TO idx_movers_cognito_sub_active;
