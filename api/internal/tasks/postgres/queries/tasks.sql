-- name: Routine :one
SELECT * FROM routine WHERE home_id = @home_id AND id = @id;

-- name: Completion :one
SELECT * FROM completion WHERE home_id = @home_id AND id = @id;

-- name: SaveRoutine :exec
INSERT INTO routine (home_id, id, name, category, date, created_at, version)
VALUES (@home_id, @id, @name, @category, @date, @created_at, @version);

-- name: SaveCompletion :exec
INSERT INTO completion (home_id, id, routine_id, task_date, completed_at, completed_by, undone_at, version)
VALUES (@home_id, @id, @routine_id, @task_date, @completed_at, @completed_by, @undone_at, @version)
ON CONFLICT (home_id, id) DO UPDATE SET
    routine_id = excluded.routine_id,
    task_date = excluded.task_date,
    completed_at = excluded.completed_at,
    completed_by = excluded.completed_by,
    undone_at = excluded.undone_at,
    version = excluded.version;

-- name: RoutinesAfter :many
SELECT * FROM routine WHERE home_id = @home_id AND version > @cursor ORDER BY version, id;

-- name: CompletionsAfter :many
SELECT * FROM completion WHERE home_id = @home_id AND version > @cursor ORDER BY version, id;
