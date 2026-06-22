-- Demo seed data: sample customers so the list/API isn't empty in demos.
-- created_by = 'system'; version starts at 0; timestamps are spread out for nicer sorting.
INSERT INTO customers (id, first_name, last_name, email, phone, created_by, created_at, last_modified_by, updated_at, version) VALUES
    ('c0000000-0000-4000-a000-000000000001', 'Olivia',  'Bennett', 'olivia.bennett@example.com',  '+44 20 7946 0011', 'system', '2026-01-12 09:15:00', NULL, '2026-01-12 09:15:00', 0),
    ('c0000000-0000-4000-a000-000000000002', 'Liam',    'Carter',  'liam.carter@example.com',     '+44 20 7946 0012', 'system', '2026-01-20 11:40:00', NULL, '2026-01-20 11:40:00', 0),
    ('c0000000-0000-4000-a000-000000000003', 'Emma',    'Davies',  'emma.davies@example.com',     '+44 20 7946 0013', 'system', '2026-02-03 14:05:00', NULL, '2026-02-03 14:05:00', 0),
    ('c0000000-0000-4000-a000-000000000004', 'Noah',    'Edwards', 'noah.edwards@example.com',    '+44 20 7946 0014', 'system', '2026-02-18 08:50:00', NULL, '2026-02-18 08:50:00', 0),
    ('c0000000-0000-4000-a000-000000000005', 'Ava',     'Foster',  'ava.foster@example.com',      '+44 20 7946 0015', 'system', '2026-03-01 16:20:00', NULL, '2026-03-01 16:20:00', 0),
    ('c0000000-0000-4000-a000-000000000006', 'James',   'Grant',   'james.grant@example.com',     '+44 20 7946 0016', 'system', '2026-03-14 10:05:00', NULL, '2026-03-14 10:05:00', 0),
    ('c0000000-0000-4000-a000-000000000007', 'Sophia',  'Hughes',  'sophia.hughes@example.com',   '+44 20 7946 0017', 'system', '2026-03-29 13:45:00', NULL, '2026-03-29 13:45:00', 0),
    ('c0000000-0000-4000-a000-000000000008', 'William', 'Iqbal',   'william.iqbal@example.com',   '+44 20 7946 0018', 'system', '2026-04-07 09:30:00', NULL, '2026-04-07 09:30:00', 0),
    ('c0000000-0000-4000-a000-000000000009', 'Isla',    'Khan',    'isla.khan@example.com',       '+44 20 7946 0019', 'system', '2026-04-22 15:10:00', NULL, '2026-04-22 15:10:00', 0),
    ('c0000000-0000-4000-a000-000000000010', 'Henry',   'Lewis',   'henry.lewis@example.com',     '+44 20 7946 0020', 'system', '2026-05-05 12:00:00', NULL, '2026-05-05 12:00:00', 0),
    ('c0000000-0000-4000-a000-000000000011', 'Mia',     'Murphy',  'mia.murphy@example.com',      '+44 20 7946 0021', 'system', '2026-05-19 17:25:00', NULL, '2026-05-19 17:25:00', 0),
    ('c0000000-0000-4000-a000-000000000012', 'Jack',    'Owen',    'jack.owen@example.com',       '+44 20 7946 0022', 'system', '2026-06-02 08:40:00', NULL, '2026-06-02 08:40:00', 0);
