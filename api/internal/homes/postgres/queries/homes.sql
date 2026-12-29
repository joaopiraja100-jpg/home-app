-- name: HasMember :one
SELECT EXISTS (SELECT FROM member WHERE home_id = @home_id AND person_id = @person_id);

-- name: PeopleOf :many
SELECT person.id, person.name
FROM person JOIN member ON member.person_id = person.id
WHERE member.home_id = @home_id
ORDER BY person.name, person.id;
