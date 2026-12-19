-- 仅供 PR #10 的 MySQL 8 旧库一次性升级。已有 visit_id 的库请跳过。
-- 先停写并备份数据库和照片文件，在独立副本演练后再选择目标库执行本脚本。
-- 不要重跑 schema.sql。DDL 会隐式提交，出错时停止执行并核对进度，不要强制继续。
-- 如果在前置校验中止且过程仍在，修正数据后可从末尾的 CALL 语句继续。
SET NAMES utf8mb4;

DELIMITER //
CREATE PROCEDURE cotra_upgrade_pr10_visits()
SQL SECURITY INVOKER
BEGIN
    DECLARE classified_count BIGINT;

    -- 先核对来源版本，防止把初始化后的新库或部分升级的库当成 PR #10 旧库。
    IF @@SESSION.foreign_key_checks <> 1 OR (
        SELECT COUNT(*) FROM (
            SELECT table_name, GROUP_CONCAT(column_name ORDER BY ordinal_position) AS cols
            FROM information_schema.columns
            WHERE table_schema = DATABASE()
              AND table_name IN ('locations', 'trip_locations', 'photos', 'photo_locations', 'travel_notes')
            GROUP BY table_name
        ) AS old_tables
        WHERE (table_name, cols) IN (
            ('locations', 'location_id,name,region_id'),
            ('trip_locations', 'trip_id,location_id,visited_at'),
            ('photos', 'photo_id,trip_id,file_path,uploaded_at'),
            ('photo_locations', 'photo_id,trip_id,location_id'),
            ('travel_notes', 'note_id,trip_id,title,content,created_at,updated_at')
        )
    ) <> 5 OR (
        SELECT COUNT(*) FROM (
            SELECT table_name, index_name, non_unique, GROUP_CONCAT(column_name ORDER BY seq_in_index) AS cols
            FROM information_schema.statistics
            WHERE table_schema = DATABASE() AND table_name IN ('trip_locations', 'photos', 'photo_locations')
            GROUP BY table_name, index_name, non_unique
        ) AS old_indexes
        WHERE (table_name, index_name, non_unique, cols) IN (
            ('trip_locations', 'PRIMARY', 0, 'trip_id,location_id'),
            ('photo_locations', 'PRIMARY', 0, 'photo_id'),
            ('photos', 'uk_photo_trip_id', 0, 'trip_id,photo_id'),
            ('photos', 'uk_photo_file_path', 0, 'file_path'),
            ('photos', 'idx_photo_trip_time', 1, 'trip_id,uploaded_at,photo_id')
        )
    ) <> 5 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '请确认已选择 PR #10 旧库并启用外键检查';
    END IF;
    IF EXISTS (SELECT 1 FROM locations GROUP BY region_id, name HAVING COUNT(*) > 1) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '存在同地区重名地点，请先核对地点和到访的对应关系';
    END IF;
    IF EXISTS (SELECT 1 FROM travel_notes) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '旧游记缺少作者，请先确认每篇的作者并单独制定回填方案';
    END IF;
    IF EXISTS (
        SELECT 1 FROM photo_locations pl
        LEFT JOIN photos p ON p.trip_id = pl.trip_id AND p.photo_id = pl.photo_id
        LEFT JOIN trip_locations v ON v.trip_id = pl.trip_id AND v.location_id = pl.location_id
        WHERE p.photo_id IS NULL OR v.location_id IS NULL
    ) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '旧照片分类引用了不存在的照片或到访，请先核对';
    END IF;

    SELECT COUNT(*) INTO classified_count FROM photo_locations;
    ALTER TABLE locations
        ADD CONSTRAINT uk_location_region_name UNIQUE (region_id, name);

    -- 旧分类外键仍引用原主键。先用临时唯一索引支持自增列，保留旧主键直到回填完成。
    ALTER TABLE trip_locations
        ADD COLUMN visit_id INT NOT NULL AUTO_INCREMENT FIRST,
        ADD UNIQUE INDEX tmp_visit_id (visit_id),
        ADD CONSTRAINT uk_trip_location_visit UNIQUE (trip_id, location_id, visited_at),
        ADD CONSTRAINT uk_trip_visit_id UNIQUE (trip_id, visit_id);

    ALTER TABLE photos
        ADD COLUMN visit_id INT DEFAULT NULL AFTER trip_id,
        ADD COLUMN caption VARCHAR(255) DEFAULT NULL AFTER file_path,
        ADD COLUMN shot_time DATETIME DEFAULT NULL AFTER caption,
        ADD COLUMN display_order INT NOT NULL DEFAULT 0 AFTER shot_time,
        ADD INDEX idx_photo_trip_order (trip_id, display_order),
        ADD CONSTRAINT fk_photo_visit FOREIGN KEY (trip_id, visit_id)
            REFERENCES trip_locations (trip_id, visit_id) ON DELETE RESTRICT;
    ALTER TABLE travel_notes
        ADD COLUMN visit_id INT DEFAULT NULL AFTER trip_id,
        ADD COLUMN author_id BIGINT NOT NULL AFTER visit_id,
        ADD CONSTRAINT fk_note_visit FOREIGN KEY (trip_id, visit_id)
            REFERENCES trip_locations (trip_id, visit_id) ON DELETE RESTRICT,
        ADD CONSTRAINT fk_note_author FOREIGN KEY (author_id)
            REFERENCES users (id) ON DELETE RESTRICT;

    -- 旧主键保证同一趟旅行的同一地点只有一次到访。未分类照片保持 visit_id 为 NULL。
    UPDATE photos p
    JOIN photo_locations pl ON pl.trip_id = p.trip_id AND pl.photo_id = p.photo_id
    JOIN trip_locations v ON v.trip_id = pl.trip_id AND v.location_id = pl.location_id
    SET p.visit_id = v.visit_id;

    IF (SELECT COUNT(*) FROM photos WHERE visit_id IS NOT NULL) <> classified_count OR EXISTS (
        SELECT 1 FROM photo_locations pl
        LEFT JOIN photos p ON p.trip_id = pl.trip_id AND p.photo_id = pl.photo_id
        LEFT JOIN trip_locations v ON v.trip_id = pl.trip_id AND v.visit_id = p.visit_id
        WHERE v.location_id IS NULL OR v.location_id <> pl.location_id
    ) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '照片归属核对失败，已保留原 photo_locations 表';
    END IF;

    DROP TABLE photo_locations;
    ALTER TABLE trip_locations
        DROP PRIMARY KEY,
        ADD PRIMARY KEY (visit_id),
        DROP INDEX tmp_visit_id;
    ALTER TABLE photos DROP INDEX uk_photo_trip_id;
END //
DELIMITER ;

CALL cotra_upgrade_pr10_visits();
DROP PROCEDURE cotra_upgrade_pr10_visits;
