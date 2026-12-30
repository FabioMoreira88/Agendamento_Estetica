ALTER TABLE unit
    ADD COLUMN color text NOT NULL DEFAULT 'PURPLE'
        CHECK (color IN ('PURPLE', 'LILAC', 'PINK', 'GOLD', 'GREEN', 'TURQUOISE', 'BLUE', 'GRAPHITE'));

COMMENT ON COLUMN unit.color IS 'Tom das telas da web e do aplicativo para quem está na unidade';
