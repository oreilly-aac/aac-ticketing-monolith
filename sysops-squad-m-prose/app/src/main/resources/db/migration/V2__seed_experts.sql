-- Seed the field experts. Expert 1 is the routing stub target required by the
-- functional requirements; expert 2 gives assignment a second location.
INSERT INTO experts (id, name, email, city, state, status, updated_at) VALUES
    (1, 'W. M. Richards', 'wmrichards1@gmail.com', 'Atlanta', 'GA', 'AVAILABLE', CURRENT_TIMESTAMP),
    (2, 'Dana Alvarez',   'dalvarez@penultimate-electronics.example', 'Austin', 'TX', 'AVAILABLE', CURRENT_TIMESTAMP);
