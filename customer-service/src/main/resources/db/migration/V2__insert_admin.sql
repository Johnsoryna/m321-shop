-- Admin nur für lokal, Passwort steht im README
INSERT INTO customer (id, email, password_hash, name, role, created_at)
VALUES ('00000000-0000-0000-0000-000000000001', 'admin@shop.ch',
        '$2a$10$2hELhikHWl8kkRCJ.XpyxeroXnkIEUcs1wlh8fs2L6RqniJGJkTWG', 'Admin', 'ADMIN', now());
