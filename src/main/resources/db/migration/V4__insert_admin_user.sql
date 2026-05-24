INSERT INTO users (email, password, full_name, role, enabled, created_at)
VALUES (
    'admin@bankcard.com',
    '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG',
    'System Administrator',
    'ROLE_ADMIN',
    true,
    CURRENT_TIMESTAMP
) ON CONFLICT (email) DO NOTHING;