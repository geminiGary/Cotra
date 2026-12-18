USE cotra;

CREATE OR REPLACE VIEW user_trip_overview AS
SELECT
    tm.user_id,
    tm.role AS my_role,
    t.trip_id,
    t.creator_id,
    u.nickname AS creator_nickname,
    t.title,
    t.start_time,
    t.end_time,
    t.description,
    t.created_at,
    (SELECT COUNT(*) FROM trip_members m WHERE m.trip_id = t.trip_id) AS member_count
FROM trip_members tm
JOIN trips t ON t.trip_id = tm.trip_id
JOIN users u ON u.id = t.creator_id;