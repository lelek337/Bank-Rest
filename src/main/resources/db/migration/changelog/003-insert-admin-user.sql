INSERT INTO users (username, password, email, role)
VALUES (
        'admin',
           -- пароль "admin123" в BCrypt
        '$2a$10$H0wP2owR/5w7VZ3PcgxAneDfVgLiQ0xq2TQxw6rltAp93M9H2pU0C',
        'admin1@mail.com',
        'ROLE_ADMIN'
       )
    ON CONFLICT (username) DO NOTHING;

