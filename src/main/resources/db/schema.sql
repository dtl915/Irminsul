CREATE TABLE topics (
    id            TEXT      NOT NULL PRIMARY KEY,
    topic_name    TEXT      NOT NULL CHECK (length(trim(topic_name)) > 0),
    root_node_id  TEXT      NOT NULL,
    updated_at    INTEGER   NOT NULL,

    FOREIGN KEY (id, root_node_id) REFERENCES nodes (topic_id, id) 
        DEFERRABLE INITIALLY DEFERRED
);


CREATE TABLE nodes (
    id            TEXT      NOT NULL PRIMARY KEY,
    topic_id      TEXT      NOT NULL,
    title         TEXT      NOT NULL CHECK (length(trim(title)) > 0),
    overview      TEXT      NOT NULL DEFAULT '',
    node_state    TEXT      NOT NULL DEFAULT 'UNVISITED' 
                            CHECK (node_state IN ('UNVISITED', 'VISITED', 'MASTERED')),
    expanded      INTEGER   NOT NULL DEFAULT 0 CHECK (expanded IN  (0, 1)),

    UNIQUE (topic_id, id),
    FOREIGN KEY (topic_id) REFERENCES topics (id) ON DELETE CASCADE
);


CREATE TABLE edges (
    topic_id      TEXT      NOT NULL,
    from_node_id  TEXT      NOT NULL,
    to_node_id    TEXT      NOT NULL,

    PRIMARY KEY (from_node_id, to_node_id),
    CHECK (from_node_id != to_node_id),
    FOREIGN KEY (topic_id, from_node_id) REFERENCES nodes (topic_id, id) ON DELETE CASCADE,
    FOREIGN KEY (topic_id, to_node_id) REFERENCES nodes (topic_id, id) ON DELETE CASCADE
);

CREATE INDEX idx_edges_to     ON edges (to_node_id);
CREATE INDEX idx_edges_topic  ON edges (topic_id);


CREATE TABLE messages(
    id            INTEGER   NOT NULL PRIMARY KEY AUTOINCREMENT,
    node_id       TEXT      NOT NULL,
    sender_role   TEXT      NOT NULL CHECK (sender_role IN ('USER', 'ASSISTANT')),
    content       TEXT      NOT NULL CHECK (length(trim(content)) > 0),
    sent_at       INTEGER   NOT NULL,

    FOREIGN KEY (node_id) REFERENCES nodes (id) ON DELETE CASCADE
);

CREATE INDEX idx_messages_node ON messages (node_id);


PRAGMA user_version = 1;