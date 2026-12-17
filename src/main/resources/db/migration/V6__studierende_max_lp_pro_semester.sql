ALTER TABLE studierende
    ADD COLUMN max_lp_pro_semester SMALLINT
        CHECK (max_lp_pro_semester BETWEEN 15 AND 35);
