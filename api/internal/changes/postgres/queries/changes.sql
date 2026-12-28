-- name: HasMember :one
SELECT EXISTS (SELECT FROM member WHERE home_id = @home_id AND person_id = @person_id);

-- name: NextVersion :one
UPDATE home SET version = version + 1 WHERE id = @home_id RETURNING version;

-- name: CurrentVersion :one
SELECT version FROM home WHERE id = @home_id;

-- name: PeopleOf :many
SELECT person.id, person.name
FROM person JOIN member ON member.person_id = person.id
WHERE member.home_id = @home_id
ORDER BY person.name, person.id;

-- name: WasApplied :one
SELECT EXISTS (SELECT FROM applied_change WHERE home_id = @home_id AND id = @id);

-- name: SaveChange :exec
INSERT INTO applied_change (home_id, id, person_id) VALUES (@home_id, @id, @person_id);
