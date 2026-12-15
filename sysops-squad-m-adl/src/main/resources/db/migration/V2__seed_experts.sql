-- Seed the field experts. Expert ID 1 is the routing stub target (wmrichards1@gmail.com).
INSERT INTO experts (id, name, email, city, state, status) VALUES
    (1, 'W. M. Richards', 'wmrichards1@gmail.com', 'Dallas', 'TX', 'AVAILABLE'),
    (2, 'Sam Patel', 'sam.patel@penultimate-electronics.example', 'Austin', 'TX', 'AVAILABLE');

ALTER TABLE experts ALTER COLUMN id RESTART WITH 3;
