-- name: NextVersion :one
UPDATE home SET version = version + 1 WHERE id = @home_id RETURNING version;

-- name: CurrentVersion :one
SELECT version FROM home WHERE id = @home_id;

-- name: WasApplied :one
SELECT EXISTS (SELECT FROM applied_change WHERE home_id = @home_id AND id = @id);

-- name: SaveChange :exec
INSERT INTO applied_change (home_id, id, person_id) VALUES (@home_id, @id, @person_id);
