CREATE DATABASE IF NOT EXISTS library_db;
USE library_db;

CREATE TABLE IF NOT EXISTS books (
  id INT AUTO_INCREMENT PRIMARY KEY,
  title VARCHAR(150) NOT NULL,
  author VARCHAR(120) NOT NULL,
  isbn VARCHAR(30) NOT NULL UNIQUE,
  total_copies INT NOT NULL,
  available_copies INT NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT chk_copies CHECK (total_copies >= 1 AND available_copies >= 0 AND available_copies <= total_copies)
);

CREATE TABLE IF NOT EXISTS book_issues (
  id INT AUTO_INCREMENT PRIMARY KEY,
  book_id INT NOT NULL,
  member_name VARCHAR(120) NOT NULL,
  member_email VARCHAR(150) NOT NULL,
  issue_date DATE NOT NULL DEFAULT (CURRENT_DATE),
  return_date DATE NULL,
  CONSTRAINT fk_issue_book FOREIGN KEY (book_id) REFERENCES books(id)
);

INSERT IGNORE INTO books(title, author, isbn, total_copies, available_copies) VALUES
('Clean Code', 'Robert C. Martin', '9780132350884', 4, 4),
('Effective Java', 'Joshua Bloch', '9780134685991', 3, 3),
('Head First Java', 'Kathy Sierra', '9780596009205', 2, 2);
