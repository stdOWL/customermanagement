-- Seed accounts (no self-registration). Passwords are BCrypt-hashed.
--   admin / admin123  (role ADMIN)
--   user  / user123   (role USER)
INSERT INTO users (id, username, password_hash, role, enabled) VALUES
    ('11111111-1111-1111-1111-111111111111', 'admin', '$2y$10$vd8/hFqs.In5rkyoclByZORpZtETnCCCmhwAjRlT5okTTQtbyBuGC', 'ADMIN', TRUE),
    ('22222222-2222-2222-2222-222222222222', 'user',  '$2y$10$C3UybDAk2VsJUyArKevHmeuNvdz2EARLHX3vfleQayEE1M9z2lv4K', 'USER',  TRUE);
