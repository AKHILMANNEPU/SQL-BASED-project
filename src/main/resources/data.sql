-- Seed default admin user (password: admin123)
INSERT IGNORE INTO users (name, email, password_hash, role)
VALUES ('Platform Admin', 'admin@prep.com', '$2a$10$lUXjaF6kXzU7ck9tFHppSOdwz0zb9hVhl6hPstcfQBs7C6HC4cbo2', 'ADMIN');

-- Seed initial topics across all 4 categories
INSERT IGNORE INTO topics (name, category) VALUES
  ('Time and Work', 'APTITUDE'),
  ('Percentages & Profit/Loss', 'APTITUDE'),
  ('Speed, Time and Distance', 'APTITUDE'),
  ('Probability & Permutations', 'APTITUDE'),
  ('Number Series & Coding-Decoding', 'REASONING'),
  ('Syllogisms & Blood Relations', 'REASONING'),
  ('Reading Comprehension & Grammar', 'VERBAL'),
  ('Synonyms, Antonyms & Idioms', 'VERBAL'),
  ('Data Structures & Algorithms', 'TECHNICAL'),
  ('Java & OOP Concepts', 'TECHNICAL'),
  ('SQL & DBMS', 'TECHNICAL'),
  ('Operating Systems & Networks', 'TECHNICAL');
