-- ============================================================
-- ReelTunes: Film Production and Resource Management System
-- Master database script for CCINFOM DB Application Project
-- Target: MySQL 8.0.16+
--
-- IMPORTANT:
-- 1. Run this script in MySQL Workbench.
-- 2. All group members should use this same schema and naming.
-- 3. Sample data is included for testing
-- ============================================================

CREATE DATABASE IF NOT EXISTS reeltunes_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE reeltunes_db;

-- Drop tables in dependency order so this script can be rerun.
DROP TABLE IF EXISTS prop_usage;
DROP TABLE IF EXISTS crew_assignment;
DROP TABLE IF EXISTS audition;
DROP TABLE IF EXISTS shooting_schedule;
DROP TABLE IF EXISTS prop;
DROP TABLE IF EXISTS crew_member;
DROP TABLE IF EXISTS talent;
DROP TABLE IF EXISTS production;

-- ============================================================
-- 1. CORE RECORD TABLES
-- ============================================================

CREATE TABLE production (
    production_code VARCHAR(20) PRIMARY KEY,
    movie_title VARCHAR(150) NOT NULL,
    genre VARCHAR(50) NOT NULL,
    director VARCHAR(100) NOT NULL,
    producer VARCHAR(100) NOT NULL,
    budget DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    start_date DATE NOT NULL,
    target_wrap_date DATE NOT NULL,
    status ENUM('pre-production', 'filming', 'post-production', 'completed')
        NOT NULL DEFAULT 'pre-production',
    CONSTRAINT chk_production_budget CHECK (budget >= 0),
    CONSTRAINT chk_production_dates CHECK (target_wrap_date >= start_date)
) ENGINE=InnoDB;

CREATE TABLE talent (
    talent_id INT AUTO_INCREMENT PRIMARY KEY,
    last_name VARCHAR(60) NOT NULL,
    first_name VARCHAR(60) NOT NULL,
    gender VARCHAR(20),
    birth_date DATE,
    contact_number VARCHAR(25),
    talent_agency VARCHAR(100),
    available BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

CREATE TABLE crew_member (
    crew_id INT AUTO_INCREMENT PRIMARY KEY,
    last_name VARCHAR(60) NOT NULL,
    first_name VARCHAR(60) NOT NULL,
    department ENUM('camera', 'sound', 'lighting', 'art', 'makeup') NOT NULL,
    position VARCHAR(80) NOT NULL,
    daily_rate DECIMAL(10,2) NOT NULL,
    contact_number VARCHAR(25),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT chk_crew_daily_rate CHECK (daily_rate >= 0)
) ENGINE=InnoDB;

CREATE TABLE prop (
    prop_code VARCHAR(20) PRIMARY KEY,
    prop_name VARCHAR(100) NOT NULL,
    category ENUM('furniture', 'weapon', 'costume', 'vehicle', 'set dressing')
        NOT NULL,
    prop_condition ENUM('good', 'needs repair', 'damaged')
        NOT NULL DEFAULT 'good',
    storage_location VARCHAR(120) NOT NULL,
    rental_cost_per_day DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    CONSTRAINT chk_prop_rental_cost CHECK (rental_cost_per_day >= 0)
) ENGINE=InnoDB;

-- ============================================================
-- 2. SUPPORTING TRANSACTION TABLES
-- ============================================================

CREATE TABLE shooting_schedule (
    schedule_id INT AUTO_INCREMENT PRIMARY KEY,
    production_code VARCHAR(20) NOT NULL,
    scene_number INT NOT NULL,
    shoot_date DATE NOT NULL,
    call_time TIME NOT NULL,
    location VARCHAR(150) NOT NULL,
    status ENUM('scheduled', 'completed', 'cancelled')
        NOT NULL DEFAULT 'scheduled',
    CONSTRAINT fk_schedule_production
        FOREIGN KEY (production_code)
        REFERENCES production(production_code)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,
    CONSTRAINT chk_scene_number CHECK (scene_number > 0),
    INDEX idx_schedule_date_status (shoot_date, status),
    INDEX idx_schedule_production (production_code)
) ENGINE=InnoDB;

CREATE TABLE audition (
    audition_id INT AUTO_INCREMENT PRIMARY KEY,
    production_code VARCHAR(20) NOT NULL,
    talent_id INT NOT NULL,
    role_auditioned_for VARCHAR(100) NOT NULL,
    audition_date DATE NOT NULL,
    result ENUM('cast', 'callback', 'rejected') NOT NULL,
    CONSTRAINT fk_audition_production
        FOREIGN KEY (production_code)
        REFERENCES production(production_code)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,
    CONSTRAINT fk_audition_talent
        FOREIGN KEY (talent_id)
        REFERENCES talent(talent_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,
    INDEX idx_audition_date (audition_date),
    INDEX idx_audition_production (production_code)
) ENGINE=InnoDB;

CREATE TABLE crew_assignment (
    assignment_id INT AUTO_INCREMENT PRIMARY KEY,
    schedule_id INT NOT NULL,
    crew_id INT NOT NULL,
    days_worked DECIMAL(5,2) NOT NULL DEFAULT 1.00,
    CONSTRAINT fk_assignment_schedule
        FOREIGN KEY (schedule_id)
        REFERENCES shooting_schedule(schedule_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,
    CONSTRAINT fk_assignment_crew
        FOREIGN KEY (crew_id)
        REFERENCES crew_member(crew_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,
    CONSTRAINT chk_days_worked CHECK (days_worked > 0),
    CONSTRAINT uq_schedule_crew UNIQUE (schedule_id, crew_id),
    INDEX idx_assignment_crew (crew_id)
) ENGINE=InnoDB;

CREATE TABLE prop_usage (
    usage_id INT AUTO_INCREMENT PRIMARY KEY,
    schedule_id INT NOT NULL,
    prop_code VARCHAR(20) NOT NULL,
    quantity_used INT UNSIGNED NOT NULL,
    CONSTRAINT fk_usage_schedule
        FOREIGN KEY (schedule_id)
        REFERENCES shooting_schedule(schedule_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,
    CONSTRAINT fk_usage_prop
        FOREIGN KEY (prop_code)
        REFERENCES prop(prop_code)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,
    CONSTRAINT chk_quantity_used CHECK (quantity_used > 0),
    CONSTRAINT uq_schedule_prop UNIQUE (schedule_id, prop_code),
    INDEX idx_usage_prop (prop_code)
) ENGINE=InnoDB;

-- ============================================================
-- 3. SAMPLE DATA
-- At least 10 records are inserted into every table.
-- ============================================================

INSERT INTO production
(production_code, movie_title, genre, director, producer, budget,
 start_date, target_wrap_date, status)
VALUES
('PRD001', 'Midnight Run', 'Thriller', 'Alex Rivera', 'Nina Cruz', 2500000.00, '2026-01-05', '2026-03-30', 'completed'),
('PRD002', 'Summer Letters', 'Romance', 'Marco Santos', 'Ella Reyes', 1800000.00, '2026-01-12', '2026-04-15', 'filming'),
('PRD003', 'The Last Signal', 'Science Fiction', 'Paolo Lim', 'Mia Torres', 3200000.00, '2026-02-01', '2026-05-20', 'filming'),
('PRD004', 'Paper Kingdom', 'Drama', 'Lara Garcia', 'Noah Flores', 1500000.00, '2026-02-10', '2026-04-25', 'post-production'),
('PRD005', 'Hidden Track', 'Mystery', 'Daniel Tan', 'Sofia Ramos', 2100000.00, '2026-03-01', '2026-06-30', 'filming'),
('PRD006', 'City of Echoes', 'Drama', 'Andre Dizon', 'Chloe Mendoza', 2750000.00, '2026-03-15', '2026-07-15', 'pre-production'),
('PRD007', 'Wild Horizon', 'Adventure', 'Rafael Bautista', 'Isla Navarro', 4000000.00, '2026-04-01', '2026-08-30', 'pre-production'),
('PRD008', 'Small Wonders', 'Comedy', 'Bea Castillo', 'Luis Aquino', 1200000.00, '2026-04-10', '2026-07-20', 'pre-production'),
('PRD009', 'Blue December', 'Romance', 'Carlo Villanueva', 'Tess Mercado', 1900000.00, '2025-12-01', '2026-02-15', 'completed'),
('PRD010', 'After the Rain', 'Drama', 'Mika Valdez', 'Enzo Garcia', 2300000.00, '2025-11-10', '2026-01-31', 'completed');

INSERT INTO talent
(talent_id, last_name, first_name, gender, birth_date, contact_number, talent_agency, available)
VALUES
(1, 'Reyes', 'Anna', 'Female', '2001-04-12', '09170000001', 'Bright Star Talent', TRUE),
(2, 'Santos', 'Miguel', 'Male', '1999-08-21', '09170000002', 'Prime Artists', FALSE),
(3, 'Cruz', 'Sofia', 'Female', '2000-01-15', '09170000003', 'Bright Star Talent', TRUE),
(4, 'Garcia', 'Daniel', 'Male', '1998-11-03', '09170000004', 'Scene One Agency', TRUE),
(5, 'Lim', 'Isabelle', 'Female', '2002-06-18', '09170000005', 'Prime Artists', FALSE),
(6, 'Dizon', 'Gabriel', 'Male', '1997-03-27', '09170000006', 'Scene One Agency', TRUE),
(7, 'Torres', 'Maya', 'Female', '2001-09-09', '09170000007', 'New Faces PH', TRUE),
(8, 'Flores', 'Nathan', 'Male', '1999-12-14', '09170000008', 'New Faces PH', FALSE),
(9, 'Mendoza', 'Chloe', 'Female', '2000-07-30', '09170000009', 'Prime Artists', TRUE),
(10, 'Aquino', 'Ethan', 'Male', '1998-05-06', '09170000010', 'Bright Star Talent', TRUE);

INSERT INTO crew_member
(crew_id, last_name, first_name, department, position, daily_rate, contact_number, active)
VALUES
(1, 'Lopez', 'Adrian', 'camera', 'Camera Operator', 1800.00, '09180000001', TRUE),
(2, 'Navarro', 'Bianca', 'camera', 'Camera Assistant', 1300.00, '09180000002', TRUE),
(3, 'Ramos', 'Carlo', 'sound', 'Sound Engineer', 1700.00, '09180000003', TRUE),
(4, 'Castillo', 'Diane', 'sound', 'Boom Operator', 1200.00, '09180000004', TRUE),
(5, 'Bautista', 'Enzo', 'lighting', 'Lighting Technician', 1500.00, '09180000005', TRUE),
(6, 'Mercado', 'Faith', 'lighting', 'Lighting Assistant', 1100.00, '09180000006', TRUE),
(7, 'Aquino', 'Gio', 'art', 'Production Designer', 2000.00, '09180000007', TRUE),
(8, 'Valdez', 'Hana', 'art', 'Set Assistant', 1250.00, '09180000008', TRUE),
(9, 'Tan', 'Ivan', 'makeup', 'Makeup Artist', 1600.00, '09180000009', TRUE),
(10, 'Dela Cruz', 'Jade', 'makeup', 'Makeup Assistant', 1000.00, '09180000010', FALSE);

INSERT INTO prop
(prop_code, prop_name, category, prop_condition, storage_location, rental_cost_per_day)
VALUES
('PRP001', 'Wooden Chair', 'furniture', 'good', 'Warehouse A - Shelf 1', 50.00),
('PRP002', 'Office Desk', 'furniture', 'good', 'Warehouse A - Shelf 2', 120.00),
('PRP003', 'Training Sword', 'weapon', 'good', 'Secure Cabinet B', 90.00),
('PRP004', 'Police Costume', 'costume', 'needs repair', 'Costume Room 1', 150.00),
('PRP005', 'Vintage Dress', 'costume', 'good', 'Costume Room 2', 200.00),
('PRP006', 'Delivery Van', 'vehicle', 'good', 'Vehicle Bay', 1500.00),
('PRP007', 'Fake Flower Set', 'set dressing', 'good', 'Warehouse B - Shelf 1', 25.00),
('PRP008', 'Old Television', 'set dressing', 'damaged', 'Repair Area', 80.00),
('PRP009', 'Dining Table', 'furniture', 'needs repair', 'Warehouse A - Shelf 3', 180.00),
('PRP010', 'Leather Jacket', 'costume', 'good', 'Costume Room 3', 100.00);

INSERT INTO shooting_schedule
(schedule_id, production_code, scene_number, shoot_date, call_time, location, status)
VALUES
(1, 'PRD001', 1, '2026-01-08', '07:00:00', 'Studio A', 'completed'),
(2, 'PRD001', 2, '2026-01-09', '08:00:00', 'Studio A', 'completed'),
(3, 'PRD002', 1, '2026-01-15', '07:30:00', 'Campus Garden', 'completed'),
(4, 'PRD002', 2, '2026-02-03', '08:00:00', 'Cafe Set', 'completed'),
(5, 'PRD003', 1, '2026-02-12', '06:30:00', 'Studio B', 'completed'),
(6, 'PRD003', 2, '2026-02-13', '07:00:00', 'Studio B', 'scheduled'),
(7, 'PRD004', 1, '2026-02-20', '08:00:00', 'Old Library Set', 'completed'),
(8, 'PRD005', 1, '2026-03-05', '07:00:00', 'Warehouse Set', 'scheduled'),
(9, 'PRD006', 1, '2026-03-18', '08:00:00', 'City Street Set', 'scheduled'),
(10, 'PRD007', 1, '2026-04-06', '06:00:00', 'Outdoor Location', 'scheduled'),
(11, 'PRD008', 1, '2026-04-15', '07:00:00', 'Studio A', 'scheduled'),
(12, 'PRD009', 1, '2025-12-05', '07:30:00', 'Beach Set', 'completed'),
(13, 'PRD010', 1, '2025-11-14', '06:30:00', 'Old Town Street', 'completed');

INSERT INTO audition
(audition_id, production_code, talent_id, role_auditioned_for, audition_date, result)
VALUES
(1, 'PRD001', 1, 'Lead Role', '2026-01-02', 'cast'),
(2, 'PRD001', 2, 'Supporting Role', '2026-01-03', 'callback'),
(3, 'PRD002', 3, 'Lead Role', '2026-01-08', 'cast'),
(4, 'PRD002', 4, 'Supporting Role', '2026-01-09', 'rejected'),
(5, 'PRD003', 5, 'Scientist', '2026-02-02', 'cast'),
(6, 'PRD003', 6, 'Pilot', '2026-02-03', 'callback'),
(7, 'PRD004', 7, 'Lead Role', '2026-02-08', 'cast'),
(8, 'PRD005', 8, 'Detective', '2026-03-01', 'rejected'),
(9, 'PRD006', 9, 'Lead Role', '2026-03-10', 'cast'),
(10, 'PRD007', 10, 'Explorer', '2026-03-25', 'callback');

INSERT INTO crew_assignment
(assignment_id, schedule_id, crew_id, days_worked)
VALUES
(1, 1, 1, 1.00),
(2, 1, 3, 1.00),
(3, 1, 5, 1.00),
(4, 1, 7, 1.00),
(5, 1, 9, 1.00),
(6, 2, 1, 1.00),
(7, 2, 2, 1.00),
(8, 2, 3, 1.00),
(9, 3, 2, 1.00),
(10, 3, 4, 1.00),
(11, 3, 6, 1.00),
(12, 4, 1, 2.00),
(13, 4, 5, 1.00),
(14, 5, 7, 1.00),
(15, 5, 8, 1.00),
(16, 6, 9, 1.00),
(17, 7, 10, 1.00),
(18, 8, 2, 1.00),
(19, 9, 4, 1.00),
(20, 10, 6, 1.00),
(21, 11, 1, 1.00),
(22, 11, 4, 1.00),
(23, 12, 2, 1.00),
(24, 12, 5, 1.00),
(25, 13, 3, 1.00),
(26, 13, 8, 1.00);

INSERT INTO prop_usage
(usage_id, schedule_id, prop_code, quantity_used)
VALUES
(1, 1, 'PRP001', 4),
(2, 1, 'PRP003', 2),
(3, 2, 'PRP004', 3),
(4, 2, 'PRP007', 10),
(5, 3, 'PRP005', 2),
(6, 4, 'PRP002', 1),
(7, 5, 'PRP006', 1),
(8, 6, 'PRP008', 1),
(9, 7, 'PRP009', 1),
(10, 8, 'PRP010', 3);

-- ============================================================
-- 4. REPORT QUERIES FOR TESTING
-- These are examples. Java will later pass the selected year
-- and month as parameters using PreparedStatement.
-- ============================================================

-- A. Production Schedule Report: year and month
-- Counts distinct shooting dates, scheduled scenes, completed scenes.
-- Replace 2026 and 1 with the selected year and month.
SELECT
    p.production_code,
    p.movie_title,
    COUNT(DISTINCT ss.shoot_date) AS total_shooting_days,
    SUM(CASE WHEN ss.status = 'scheduled' THEN 1 ELSE 0 END) AS scenes_scheduled,
    SUM(CASE WHEN ss.status = 'completed' THEN 1 ELSE 0 END) AS scenes_completed
FROM production p
LEFT JOIN shooting_schedule ss
    ON p.production_code = ss.production_code
    AND YEAR(ss.shoot_date) = 2026
    AND MONTH(ss.shoot_date) = 1
GROUP BY p.production_code, p.movie_title
ORDER BY p.movie_title;

-- B. Casting Report: year and month
-- Talents cast is counted as distinct talent records with a cast result.
SELECT
    p.production_code,
    p.movie_title,
    COUNT(a.audition_id) AS total_auditions,
    COUNT(DISTINCT CASE WHEN a.result = 'cast' THEN a.talent_id END) AS total_talents_cast
FROM production p
LEFT JOIN audition a
    ON p.production_code = a.production_code
    AND YEAR(a.audition_date) = 2026
    AND MONTH(a.audition_date) = 1
GROUP BY p.production_code, p.movie_title
ORDER BY p.movie_title;

-- C. Crew Cost Report: year and month
-- Crew count is DISTINCT so a crew member assigned to multiple
-- schedules in the selected month is counted once.
-- Labor cost adds the cost of every assignment.
SELECT
    cm.department,
    COUNT(DISTINCT cm.crew_id) AS total_crew_members_assigned,
    SUM(ca.days_worked * cm.daily_rate) AS total_labor_cost
FROM crew_assignment ca
JOIN crew_member cm
    ON ca.crew_id = cm.crew_id
JOIN shooting_schedule ss
    ON ca.schedule_id = ss.schedule_id
WHERE YEAR(ss.shoot_date) = 2026
  AND MONTH(ss.shoot_date) = 1
GROUP BY cm.department
ORDER BY cm.department;

-- D. Prop Usage Report: year
-- Rental cost = quantity used * daily rental cost (each schedule entry is one shoot day).
SELECT
    pr.category,
    SUM(pu.quantity_used) AS total_quantity_used,
    SUM(pu.quantity_used * pr.rental_cost_per_day) AS total_prop_rental_cost
FROM prop_usage pu
JOIN prop pr
    ON pu.prop_code = pr.prop_code
JOIN shooting_schedule ss
    ON pu.schedule_id = ss.schedule_id
WHERE YEAR(ss.shoot_date) = 2026
GROUP BY pr.category
ORDER BY pr.category;

-- ============================================================
-- 5. QUICK CHECKS
-- Each query should return a count of at least 10.
-- ============================================================
SELECT 'production' AS table_name, COUNT(*) AS record_count FROM production
UNION ALL
SELECT 'talent', COUNT(*) FROM talent
UNION ALL
SELECT 'crew_member', COUNT(*) FROM crew_member
UNION ALL
SELECT 'prop', COUNT(*) FROM prop
UNION ALL
SELECT 'audition', COUNT(*) FROM audition
UNION ALL
SELECT 'shooting_schedule', COUNT(*) FROM shooting_schedule
UNION ALL
SELECT 'crew_assignment', COUNT(*) FROM crew_assignment
UNION ALL
SELECT 'prop_usage', COUNT(*) FROM prop_usage;

-- End of ReelTunes master database script.
