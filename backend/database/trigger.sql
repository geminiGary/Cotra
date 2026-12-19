USE cotra;

DROP TRIGGER IF EXISTS trip_trigger;

DELIMITER //
CREATE TRIGGER trip_trigger
AFTER INSERT ON trips
FOR EACH ROW
BEGIN
    INSERT INTO trip_members (trip_id, user_id, role)
    VALUES (NEW.trip_id, NEW.creator_id, 'owner');
END // 
DELIMITER ;