-- +goose Up
CREATE TABLE home (
    id uuid PRIMARY KEY,
    -- Grows with each change in the home. A row keeps the version it last changed in.
    version bigint NOT NULL DEFAULT 0
);

CREATE TABLE person (
    id uuid PRIMARY KEY,
    name text NOT NULL
);

-- A person belongs to one home at a time.
CREATE TABLE member (
    person_id uuid PRIMARY KEY REFERENCES person,
    home_id uuid NOT NULL REFERENCES home
);
CREATE INDEX member_home_id ON member (home_id);

-- The keys of the changes that were applied, so that none is applied twice.
CREATE TABLE applied_change (
    home_id uuid NOT NULL REFERENCES home,
    id uuid NOT NULL,
    person_id uuid NOT NULL REFERENCES person,
    applied_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (home_id, id)
);

-- The home is part of the key, so a row can never point to another home's.
CREATE TABLE routine (
    home_id uuid NOT NULL REFERENCES home,
    id uuid NOT NULL,
    name text NOT NULL,
    category text NOT NULL,
    date date NOT NULL,
    created_at timestamptz NOT NULL,
    version bigint NOT NULL,
    PRIMARY KEY (home_id, id)
);
CREATE INDEX routine_version ON routine (home_id, version);

CREATE TABLE completion (
    home_id uuid NOT NULL REFERENCES home,
    id uuid NOT NULL,
    routine_id uuid NOT NULL,
    task_date date NOT NULL,
    completed_at timestamptz NOT NULL,
    completed_by uuid NOT NULL REFERENCES person,
    undone_at timestamptz,
    version bigint NOT NULL,
    PRIMARY KEY (home_id, id),
    FOREIGN KEY (home_id, routine_id) REFERENCES routine (home_id, id)
);
CREATE INDEX completion_version ON completion (home_id, version);
CREATE INDEX completion_routine ON completion (home_id, routine_id);
