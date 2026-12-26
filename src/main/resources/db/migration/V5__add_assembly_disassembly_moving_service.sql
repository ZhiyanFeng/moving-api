-- Adds the "Assembly / Disassembly" moving service (furniture assembly and
-- disassembly, e.g. beds, cabinets, shelving), appended via a new migration
-- rather than editing V2__populate_lookup_data.sql's INSERT directly, since
-- that migration has already been applied and checksummed.
INSERT INTO moving_services (code, name, description, is_active) VALUES
    ('ASSEMBLY_DISASSEMBLY', 'Assembly / Disassembly', 'Furniture assembly and disassembly', TRUE);
