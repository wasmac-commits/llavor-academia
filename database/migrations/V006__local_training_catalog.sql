-- ETAPA 23. Local administrator authorization required; consistent backup first.
-- Stop on first error, no --force or automatic retry of partial DDL.
USE llavor_academia;
SET @llavor_v006_guard=IF(
 EXISTS(SELECT 1 FROM information_schema.TABLES WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='i18n_local_catalog')
 AND NOT EXISTS(SELECT 1 FROM information_schema.TABLES WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME IN ('training_local_manifests','training_local_heads','training_local_publications')),
 'SELECT 1 AS V006_PREFLIGHT_OK','SELECT V006_ABORT_MISSING_V005_OR_PARTIAL_INSTALLATION');
PREPARE llavor_v006_check FROM @llavor_v006_guard; EXECUTE llavor_v006_check; DEALLOCATE PREPARE llavor_v006_check;
SET @llavor_v006_guard=NULL;
CREATE TABLE training_local_manifests (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,local_classroom_id BIGINT NOT NULL,
 revision BIGINT NOT NULL,payload LONGTEXT NOT NULL,digest CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,installed_at DATETIME(6) NOT NULL,
 UNIQUE KEY uk_training_local_revision(local_classroom_id,revision),
 UNIQUE KEY uk_training_local_manifest_scope(id,local_classroom_id),
 CONSTRAINT fk_training_manifest_classroom FOREIGN KEY(local_classroom_id) REFERENCES classrooms(id) ON DELETE RESTRICT,
 CONSTRAINT ck_training_manifest_revision CHECK(revision>=0),
 CONSTRAINT ck_training_manifest_digest CHECK(digest REGEXP '^[0-9a-f]{64}$'),
 CONSTRAINT ck_training_manifest_payload CHECK(JSON_VALID(payload) AND OCTET_LENGTH(payload)<=25165824)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE training_local_heads (
 local_classroom_id BIGINT NOT NULL PRIMARY KEY,revision BIGINT NOT NULL,manifest_id BIGINT NOT NULL,version BIGINT NOT NULL DEFAULT 0,
 KEY ix_training_head_manifest(manifest_id,local_classroom_id),
 CONSTRAINT fk_training_head_classroom FOREIGN KEY(local_classroom_id) REFERENCES classrooms(id) ON DELETE RESTRICT,
 CONSTRAINT fk_training_head_manifest FOREIGN KEY(manifest_id,local_classroom_id) REFERENCES training_local_manifests(id,local_classroom_id) ON DELETE RESTRICT,
 CONSTRAINT ck_training_local_head CHECK(revision>=0 AND version>=0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE training_local_publications (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 portal_id VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
 course_id VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
 publication_id BIGINT NOT NULL,publication_version BIGINT NOT NULL,
 digest CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
 UNIQUE KEY uk_training_local_publication(portal_id,publication_id),
 UNIQUE KEY uk_training_local_course_version(portal_id,course_id,publication_version),
 CONSTRAINT ck_training_local_publication CHECK(publication_id>0 AND publication_version>0),
 CONSTRAINT ck_training_local_publication_digest CHECK(digest REGEXP '^[0-9a-f]{64}$'),
 CONSTRAINT ck_training_local_source_uuid CHECK(portal_id REGEXP '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$' AND course_id REGEXP '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
-- No assignments, courses, purchases, entitlements, memberships or academic content are seeded.
