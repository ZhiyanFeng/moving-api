-- =============================================================
-- Seed: Lookup Data
-- =============================================================


INSERT INTO rfq_statuses (name, description) VALUES
    ('OPEN',      'The customer posted the request, and movers can see it and place bids'),
    ('CLOSED',  'A bid was accepted! The RFQ is now locked. A new row is instantly born in the moves ' ||
                        'table to handle the scheduling and execution'),
    ('CANCELLED', 'Customer changed their mind before a bid was accepted. The RFQ is now locked and no further bids can be submitted');

INSERT INTO bid_statuses (name, description) VALUES
    ('PENDING',   'Bid has been submitted and is awaiting a decision'),
    ('ACCEPTED',  'Bid has been accepted by the customer'),
    ('REJECTED',  'Bid was declined by the customer'),
    ('WITHDRAWN', 'Mover retracted the bid before it was accepted or rejected');


-- =============================================================
-- Geography: Countries -> Subdivisions -> Metro Areas -> Sub Areas
-- =============================================================
INSERT INTO booking_statuses (name) VALUES
    ('SCHEDULED'),
    ('IN_PROGRESS'),
    ('COMPLETED'),
    ('CANCELLED');

INSERT INTO countries (code, name) VALUES
    ('CA', 'Canada');

INSERT INTO subdivisions (country_id, code, name) VALUES
    ((SELECT id FROM countries WHERE code = 'CA'), 'ON', 'Ontario'),
    ((SELECT id FROM countries WHERE code = 'CA'), 'QC', 'Quebec');

INSERT INTO metro_areas (subdivision_id, name, description) VALUES
    ((SELECT id FROM subdivisions WHERE code = 'ON'), 'GREATER_TORONTO_AREA',     'Greater Toronto Area'),
    ((SELECT id FROM subdivisions WHERE code = 'ON'), 'OTTAWA_AREA',              'Ottawa metropolitan area'),
    ((SELECT id FROM subdivisions WHERE code = 'ON'), 'HAMILTON_AREA',            'Hamilton metropolitan area'),
    ((SELECT id FROM subdivisions WHERE code = 'ON'), 'KITCHENER_WATERLOO_AREA',  'Kitchener-Waterloo-Cambridge area'),
    ((SELECT id FROM subdivisions WHERE code = 'ON'), 'LONDON_AREA',              'London metropolitan area'),
    ((SELECT id FROM subdivisions WHERE code = 'ON'), 'WINDSOR_AREA',             'Windsor metropolitan area'),
    ((SELECT id FROM subdivisions WHERE code = 'ON'), 'NIAGARA_AREA',             'Niagara region'),
    ((SELECT id FROM subdivisions WHERE code = 'ON'), 'BARRIE_AREA',              'Barrie / Simcoe county area'),
    ((SELECT id FROM subdivisions WHERE code = 'ON'), 'KINGSTON_AREA',            'Kingston area'),
    ((SELECT id FROM subdivisions WHERE code = 'ON'), 'SUDBURY_AREA',             'Greater Sudbury area'),
    ((SELECT id FROM subdivisions WHERE code = 'ON'), 'THUNDER_BAY_AREA',         'Thunder Bay area'),
    ((SELECT id FROM subdivisions WHERE code = 'QC'), 'MONTREAL_AREA',           'Greater Montreal Area');

INSERT INTO sub_areas (metro_area_id, name, description) VALUES
    -- Greater Toronto Area
    ((SELECT id FROM metro_areas WHERE name = 'GREATER_TORONTO_AREA'), 'DOWNTOWN_TORONTO', 'Downtown Toronto core'),
    ((SELECT id FROM metro_areas WHERE name = 'GREATER_TORONTO_AREA'), 'NORTH_YORK',        'North York region'),
    ((SELECT id FROM metro_areas WHERE name = 'GREATER_TORONTO_AREA'), 'SCARBOROUGH',       'Scarborough region'),
    ((SELECT id FROM metro_areas WHERE name = 'GREATER_TORONTO_AREA'), 'ETOBICOKE',         'Etobicoke region'),
    ((SELECT id FROM metro_areas WHERE name = 'GREATER_TORONTO_AREA'), 'MISSISSAUGA',       'Mississauga area'),
    ((SELECT id FROM metro_areas WHERE name = 'GREATER_TORONTO_AREA'), 'BRAMPTON',          'Brampton area'),
    ((SELECT id FROM metro_areas WHERE name = 'GREATER_TORONTO_AREA'), 'MARKHAM',           'Markham area'),
    ((SELECT id FROM metro_areas WHERE name = 'GREATER_TORONTO_AREA'), 'VAUGHAN',           'Vaughan area'),

    -- Ottawa Area
    ((SELECT id FROM metro_areas WHERE name = 'OTTAWA_AREA'), 'DOWNTOWN_OTTAWA', 'Downtown Ottawa core'),
    ((SELECT id FROM metro_areas WHERE name = 'OTTAWA_AREA'), 'KANATA',         'Kanata suburb'),
    ((SELECT id FROM metro_areas WHERE name = 'OTTAWA_AREA'), 'ORLEANS',        'Orleans suburb'),

    -- Hamilton Area
    ((SELECT id FROM metro_areas WHERE name = 'HAMILTON_AREA'), 'DOWNTOWN_HAMILTON', 'Downtown Hamilton core'),
    ((SELECT id FROM metro_areas WHERE name = 'HAMILTON_AREA'), 'STONEY_CREEK',      'Stoney Creek suburb'),
    ((SELECT id FROM metro_areas WHERE name = 'HAMILTON_AREA'), 'ANCASTER',          'Ancaster suburb'),

    -- Kitchener-Waterloo Area
    ((SELECT id FROM metro_areas WHERE name = 'KITCHENER_WATERLOO_AREA'), 'KITCHENER', 'Kitchener'),
    ((SELECT id FROM metro_areas WHERE name = 'KITCHENER_WATERLOO_AREA'), 'WATERLOO',  'Waterloo'),
    ((SELECT id FROM metro_areas WHERE name = 'KITCHENER_WATERLOO_AREA'), 'CAMBRIDGE', 'Cambridge'),

    -- London Area
    ((SELECT id FROM metro_areas WHERE name = 'LONDON_AREA'), 'DOWNTOWN_LONDON', 'Downtown London core'),
    ((SELECT id FROM metro_areas WHERE name = 'LONDON_AREA'), 'NORTH_LONDON',    'North London'),
    ((SELECT id FROM metro_areas WHERE name = 'LONDON_AREA'), 'SOUTH_LONDON',    'South London'),

    -- Windsor Area
    ((SELECT id FROM metro_areas WHERE name = 'WINDSOR_AREA'), 'DOWNTOWN_WINDSOR', 'Downtown Windsor core'),
    ((SELECT id FROM metro_areas WHERE name = 'WINDSOR_AREA'), 'TECUMSEH',         'Tecumseh suburb'),

    -- Niagara Area
    ((SELECT id FROM metro_areas WHERE name = 'NIAGARA_AREA'), 'ST_CATHARINES',  'St. Catharines'),
    ((SELECT id FROM metro_areas WHERE name = 'NIAGARA_AREA'), 'NIAGARA_FALLS',  'Niagara Falls'),
    ((SELECT id FROM metro_areas WHERE name = 'NIAGARA_AREA'), 'WELLAND',        'Welland'),

    -- Barrie Area
    ((SELECT id FROM metro_areas WHERE name = 'BARRIE_AREA'), 'DOWNTOWN_BARRIE', 'Downtown Barrie core'),
    ((SELECT id FROM metro_areas WHERE name = 'BARRIE_AREA'), 'INNISFIL',        'Innisfil suburb'),

    -- Kingston Area
    ((SELECT id FROM metro_areas WHERE name = 'KINGSTON_AREA'), 'DOWNTOWN_KINGSTON', 'Downtown Kingston core'),

    -- Sudbury Area
    ((SELECT id FROM metro_areas WHERE name = 'SUDBURY_AREA'), 'DOWNTOWN_SUDBURY', 'Downtown Sudbury core'),

    -- Thunder Bay Area
    ((SELECT id FROM metro_areas WHERE name = 'THUNDER_BAY_AREA'), 'DOWNTOWN_THUNDER_BAY', 'Downtown Thunder Bay core'),

    -- Montreal Area
    ((SELECT id FROM metro_areas WHERE name = 'MONTREAL_AREA'), 'DOWNTOWN_MONTREAL',  'Downtown Montreal core'),
    ((SELECT id FROM metro_areas WHERE name = 'MONTREAL_AREA'), 'PLATEAU_MONT_ROYAL', 'Plateau-Mont-Royal'),
    ((SELECT id FROM metro_areas WHERE name = 'MONTREAL_AREA'), 'LAVAL',              'Laval'),
    ((SELECT id FROM metro_areas WHERE name = 'MONTREAL_AREA'), 'LONGUEUIL',          'Longueuil');


INSERT INTO moving_services (code, name, description, is_active) VALUES
    ('RESIDENTIAL_MOVING', 'Residential Moving',       'Full-service residential moving', TRUE),
    ('SMALL_MOVING',       'Small Moving',             'Small items and furniture moving', TRUE),
    ('TRASH_GARBAGE',      'Trash & Garbage Removal',  'Trash and garbage removal', TRUE),
    ('COMMERCIAL_MOVING',  'Commercial Moving',        'Office and commercial relocation services', TRUE),
    ('STORAGE_SOLUTIONS',  'Storage Solutions',        'Short-term and long-term storage options', TRUE);

-- =============================================================
-- Property Types: dwelling classification shared across all moving
-- services, used for access questions (ask_elevator) and backend
-- cubic-feet estimation (base_cubic_feet) - see RfqService.
-- =============================================================
INSERT INTO property_types (slug, display_name, base_cubic_feet, ask_elevator, display_order) VALUES
    ('house',     'House',        500, FALSE, 10),
    ('townhouse', 'Townhouse',    450, FALSE, 20),
    ('apartment', 'Apartment',    400, TRUE,  30),
    ('basement',  'Basement',     350, FALSE, 40),
    ('storage',   'Storage Unit', 300, FALSE, 50);

-- =============================================================
-- Bids: truck catalog + default charge/unit rules
-- =============================================================
INSERT INTO truck_types (code, display_name, capacity_cuft, recommended_for, sort_order) VALUES
    ('CARGO_VAN', 'Cargo / Sprinter Van', 400,  'Studio / Few Items',    1),
    ('BOX_16FT',  '16 ft Box Truck',      800,  '1–2 Bedroom Condo/Apt', 2),
    ('BOX_20FT',  '20 ft Box Truck',      1100, '2–3 Bedroom Home',      3),
    ('BOX_26FT',  '26 ft Box Truck',      1700, '3–4+ Bedroom House',    4);

INSERT INTO category_unit_rules (category, unit_type, is_default, allow_conditional, sort_order) VALUES
    ('STAIRS',            'PER_FLIGHT', TRUE,  TRUE, 1),
    ('HEAVY_ITEM',        'PER_ITEM',   TRUE,  TRUE, 2),
    ('PACKING_SUPPLIES',  'PER_ITEM',   TRUE,  TRUE, 3);

-- =============================================================
-- Metro-area resolution: city name -> metro area aliases
-- =============================================================
INSERT INTO metro_area_city_aliases (city_name, metro_area_id) VALUES
    -- Greater Toronto Area
    ('toronto',      (SELECT id FROM metro_areas WHERE name = 'GREATER_TORONTO_AREA')),
    ('north york',   (SELECT id FROM metro_areas WHERE name = 'GREATER_TORONTO_AREA')),
    ('scarborough',  (SELECT id FROM metro_areas WHERE name = 'GREATER_TORONTO_AREA')),
    ('etobicoke',    (SELECT id FROM metro_areas WHERE name = 'GREATER_TORONTO_AREA')),
    ('mississauga',  (SELECT id FROM metro_areas WHERE name = 'GREATER_TORONTO_AREA')),
    ('brampton',     (SELECT id FROM metro_areas WHERE name = 'GREATER_TORONTO_AREA')),
    ('markham',      (SELECT id FROM metro_areas WHERE name = 'GREATER_TORONTO_AREA')),
    ('vaughan',      (SELECT id FROM metro_areas WHERE name = 'GREATER_TORONTO_AREA')),

    -- Ottawa Area
    ('ottawa',  (SELECT id FROM metro_areas WHERE name = 'OTTAWA_AREA')),
    ('kanata',  (SELECT id FROM metro_areas WHERE name = 'OTTAWA_AREA')),
    ('orleans', (SELECT id FROM metro_areas WHERE name = 'OTTAWA_AREA')),

    -- Hamilton Area
    ('hamilton',     (SELECT id FROM metro_areas WHERE name = 'HAMILTON_AREA')),
    ('stoney creek', (SELECT id FROM metro_areas WHERE name = 'HAMILTON_AREA')),
    ('ancaster',     (SELECT id FROM metro_areas WHERE name = 'HAMILTON_AREA')),

    -- Kitchener-Waterloo Area
    ('kitchener', (SELECT id FROM metro_areas WHERE name = 'KITCHENER_WATERLOO_AREA')),
    ('waterloo',  (SELECT id FROM metro_areas WHERE name = 'KITCHENER_WATERLOO_AREA')),
    ('cambridge', (SELECT id FROM metro_areas WHERE name = 'KITCHENER_WATERLOO_AREA')),

    -- London Area
    ('london', (SELECT id FROM metro_areas WHERE name = 'LONDON_AREA')),

    -- Windsor Area
    ('windsor',  (SELECT id FROM metro_areas WHERE name = 'WINDSOR_AREA')),
    ('tecumseh', (SELECT id FROM metro_areas WHERE name = 'WINDSOR_AREA')),

    -- Niagara Area
    ('st. catharines', (SELECT id FROM metro_areas WHERE name = 'NIAGARA_AREA')),
    ('st catharines',  (SELECT id FROM metro_areas WHERE name = 'NIAGARA_AREA')),
    ('niagara falls',  (SELECT id FROM metro_areas WHERE name = 'NIAGARA_AREA')),
    ('welland',        (SELECT id FROM metro_areas WHERE name = 'NIAGARA_AREA')),

    -- Barrie Area
    ('barrie',   (SELECT id FROM metro_areas WHERE name = 'BARRIE_AREA')),
    ('innisfil', (SELECT id FROM metro_areas WHERE name = 'BARRIE_AREA')),

    -- Kingston Area
    ('kingston', (SELECT id FROM metro_areas WHERE name = 'KINGSTON_AREA')),

    -- Sudbury Area
    ('sudbury',         (SELECT id FROM metro_areas WHERE name = 'SUDBURY_AREA')),
    ('greater sudbury', (SELECT id FROM metro_areas WHERE name = 'SUDBURY_AREA')),

    -- Thunder Bay Area
    ('thunder bay', (SELECT id FROM metro_areas WHERE name = 'THUNDER_BAY_AREA')),

    -- Montreal Area
    ('montreal',  (SELECT id FROM metro_areas WHERE name = 'MONTREAL_AREA')),
    ('montréal',  (SELECT id FROM metro_areas WHERE name = 'MONTREAL_AREA')),
    ('laval',     (SELECT id FROM metro_areas WHERE name = 'MONTREAL_AREA')),
    ('longueuil', (SELECT id FROM metro_areas WHERE name = 'MONTREAL_AREA'));


-- =============================================================
-- Seed: Review attribute tags (review_tags table defined in V1)
-- =============================================================
INSERT INTO review_tags (code, label, sentiment) VALUES
    ('ON_TIME',             'On Time',             'POSITIVE'),
    ('CAREFUL_WITH_ITEMS',  'Careful with Items',  'POSITIVE'),
    ('FRIENDLY',            'Friendly & Polite',   'POSITIVE'),
    ('GOOD_VALUE',          'Good Value',          'POSITIVE'),
    ('FAST_EFFICIENT',      'Fast & Efficient',    'POSITIVE'),
    ('LATE',                'Arrived Late',        'NEGATIVE'),
    ('DAMAGED_ITEM',        'Damaged Item',        'NEGATIVE'),
    ('POOR_COMMUNICATION',  'Poor Communication',  'NEGATIVE');
