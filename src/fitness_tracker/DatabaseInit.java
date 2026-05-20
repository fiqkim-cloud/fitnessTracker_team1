package fitness_tracker;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseInit {
    
    public static void createTables() {
        String[] createTableQueries = {
            // 1. Users Table
            """
            CREATE TABLE IF NOT EXISTS users (
                user_id INT PRIMARY KEY AUTO_INCREMENT,
                email VARCHAR(255) UNIQUE NOT NULL,
                password_hash VARCHAR(255) NOT NULL,
                name VARCHAR(100) NOT NULL,
                weight DECIMAL(5,2),
                height DECIMAL(5,2),
                age INT,
                gender ENUM('Male', 'Female', 'Other'),
                is_admin BOOLEAN DEFAULT FALSE,
                is_deleted BOOLEAN DEFAULT FALSE,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                INDEX idx_email (email),
                INDEX idx_is_deleted (is_deleted)
            )
            """,
            
            // 2. Security Questions Bank Table
            """
            CREATE TABLE IF NOT EXISTS security_questions_bank (
                question_id INT PRIMARY KEY AUTO_INCREMENT,
                question_text TEXT NOT NULL,
                is_active BOOLEAN DEFAULT TRUE,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
            """,
            
            // 3. User Security Answers Table
            """
            CREATE TABLE IF NOT EXISTS user_security_answers (
                answer_id INT PRIMARY KEY AUTO_INCREMENT,
                user_id INT NOT NULL,
                question_id INT NOT NULL,
                answer_hash VARCHAR(255) NOT NULL,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
                FOREIGN KEY (question_id) REFERENCES security_questions_bank(question_id),
                UNIQUE KEY unique_user_question (user_id, question_id),
                INDEX idx_user_answers (user_id)
            )
            """,
            
            // 4. Sport Types Table
            """
            CREATE TABLE IF NOT EXISTS sport_types (
                sport_id INT PRIMARY KEY AUTO_INCREMENT,
                user_id INT NOT NULL,
                sport_name VARCHAR(100) NOT NULL,
                calories_per_hour DECIMAL(8,2),
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
                UNIQUE KEY unique_user_sport (user_id, sport_name),
                INDEX idx_user_sports (user_id)
            )
            """,
            
            // 5. Workout Records Table
            """
            CREATE TABLE IF NOT EXISTS workout_records (
                workout_id INT PRIMARY KEY AUTO_INCREMENT,
                user_id INT NOT NULL,
                sport_id INT NOT NULL,
                duration_minutes INT NOT NULL,
                calories_burned DECIMAL(8,2),
                workout_date DATE NOT NULL,
                start_time TIME,
                end_time TIME,
                notes TEXT,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
                FOREIGN KEY (sport_id) REFERENCES sport_types(sport_id) ON DELETE CASCADE,
                INDEX idx_user_date (user_id, workout_date),
                INDEX idx_user_sport (user_id, sport_id),
                INDEX idx_date (workout_date)
            )
            """,
            
            // 6. Weight Records Table
            """
            CREATE TABLE IF NOT EXISTS weight_records (
                weight_id INT PRIMARY KEY AUTO_INCREMENT,
                user_id INT NOT NULL,
                weight DECIMAL(5,2) NOT NULL,
                record_date DATE NOT NULL,
                notes VARCHAR(255),
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
                UNIQUE KEY unique_user_date (user_id, record_date),
                INDEX idx_user_weight_history (user_id, record_date)
            )
            """,
            
            // 7. User Goals/Targets Table
            """
            CREATE TABLE IF NOT EXISTS user_goals (
                goal_id INT PRIMARY KEY AUTO_INCREMENT,
                user_id INT NOT NULL,
                target_weight DECIMAL(5,2),
                target_weekly_workout_minutes INT,
                target_monthly_calories_burn DECIMAL(10,2),
                start_date DATE NOT NULL,
                end_date DATE,
                is_active BOOLEAN DEFAULT TRUE,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
                INDEX idx_user_active_goals (user_id, is_active)
            )
            """,
            
            // 8. Body Fat Records Table
            """
            CREATE TABLE IF NOT EXISTS body_fat_records (
                record_id INT PRIMARY KEY AUTO_INCREMENT,
                user_id INT NOT NULL,
                body_fat_percentage DECIMAL(4,1),
                record_date DATE NOT NULL,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
                UNIQUE KEY unique_user_date_bf (user_id, record_date),
                INDEX idx_user_bf (user_id, record_date)
            )
            """
        };
        
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            
            System.out.println("🔄 Creating database tables...\n");
            
            for (int i = 0; i < createTableQueries.length; i++) {
                stmt.execute(createTableQueries[i]);
                System.out.println("✅ Table " + (i + 1) + " created successfully!");
            }
            
            System.out.println("\n🎉 All tables created successfully!");
            
            // Insert default security questions
            insertDefaultSecurityQuestions(conn);
            
            // Insert default admin account (you'll need to hash the password)
            insertDefaultAdminAccount(conn);
            
        } catch (SQLException e) {
            System.err.println("❌ Error creating tables: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private static void insertDefaultSecurityQuestions(Connection conn) {
        String[] questions = {
            "What is your mother's maiden name?",
            "What was the name of your first pet?",
            "What was your first car?",
            "What city were you born in?",
            "What is your favorite book?",
            "What was your elementary school name?",
            "What is your father's middle name?",
            "What was your first job?"
        };
        
        String checkQuery = "SELECT COUNT(*) FROM security_questions_bank";
        String insertQuery = "INSERT INTO security_questions_bank (question_text) VALUES (?)";
        
        try (var stmt = conn.prepareStatement(checkQuery);
             var rs = stmt.executeQuery()) {
            
            if (rs.next() && rs.getInt(1) == 0) {
                try (var pstmt = conn.prepareStatement(insertQuery)) {
                    for (String question : questions) {
                        pstmt.setString(1, question);
                        pstmt.addBatch();
                    }
                    pstmt.executeBatch();
                    System.out.println("📝 Inserted " + questions.length + " default security questions");
                }
            } else {
                System.out.println("📝 Security questions already exist, skipping insertion");
            }
        } catch (SQLException e) {
            System.err.println("⚠️ Warning: Could not insert security questions: " + e.getMessage());
        }
    }
    
    private static void insertDefaultAdminAccount(Connection conn) {
        // Note: You should hash this password properly!
        // For demonstration, I'm using a placeholder
        // In production, use BCrypt or SHA-256 with salt
        
        String checkQuery = "SELECT COUNT(*) FROM users WHERE is_admin = TRUE";
        String insertQuery = """
            INSERT INTO users (email, password_hash, name, is_admin) 
            VALUES (?, ?, ?, TRUE)
            ON DUPLICATE KEY UPDATE email = email
            """;
        
        try (var stmt = conn.prepareStatement(checkQuery);
             var rs = stmt.executeQuery()) {
            
            if (rs.next() && rs.getInt(1) == 0) {
                // IMPORTANT: Hash this password properly!
                // This is just a placeholder. Use BCrypt or similar
                String adminEmail = "admin@example.com";
                String adminPasswordHash = hashPassword("admin123"); // You need to implement this
                String adminName = "System Admin";
                
                try (var pstmt = conn.prepareStatement(insertQuery)) {
                    pstmt.setString(1, adminEmail);
                    pstmt.setString(2, adminPasswordHash);
                    pstmt.setString(3, adminName);
                    pstmt.executeUpdate();
                    System.out.println("👑 Default admin account created: " + adminEmail);
                    System.out.println("   Password: admin123 (change this in production!)");
                }
            } else {
                System.out.println("👑 Admin account already exists, skipping insertion");
            }
        } catch (SQLException e) {
            System.err.println("⚠️ Warning: Could not insert admin account: " + e.getMessage());
        }
    }
    
    private static String hashPassword(String password) {
        // This is a placeholder - you should use a proper hashing library
        // For production, use BCrypt or SHA-256 with salt
        // Example with BCrypt: return BCrypt.hashpw(password, BCrypt.gensalt());
        
        // Simple placeholder - DON'T USE THIS IN PRODUCTION
        return "hashed_" + password; 
    }
    
    public static void dropAllTables() {
        String[] dropQueries = {
            "DROP TABLE IF EXISTS body_fat_records",
            "DROP TABLE IF EXISTS user_goals",
            "DROP TABLE IF EXISTS weight_records",
            "DROP TABLE IF EXISTS workout_records",
            "DROP TABLE IF EXISTS sport_types",
            "DROP TABLE IF EXISTS user_security_answers",
            "DROP TABLE IF EXISTS security_questions_bank",
            "DROP TABLE IF EXISTS users"
        };
        
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            
            System.out.println("🔄 Dropping all tables...\n");
            
            for (String query : dropQueries) {
                stmt.execute(query);
                System.out.println("🗑️ Executed: " + query);
            }
            
            System.out.println("\n✅ All tables dropped successfully!");
            
        } catch (SQLException e) {
            System.err.println("❌ Error dropping tables: " + e.getMessage());
        }
    }
    
    public static void main(String[] args) {
        System.out.println("=== FITNESS TRACKER DATABASE INITIALIZATION ===\n");
        
        // Test database connection first
        try (Connection conn = DBConnection.getConnection()) {
            if (conn != null) {
                System.out.println("✅ Database connection successful!\n");
            }
        } catch (SQLException e) {
            System.err.println("❌ Database connection failed: " + e.getMessage());
            System.err.println("Please check your MySQL service and credentials in DBConnection.java");
            return;
        }
        
        // Create all tables
        createTables();
        
        // Optional: Uncomment to drop all tables (use with caution!)
        // dropAllTables();
        
        System.out.println("\n=== INITIALIZATION COMPLETE ===");
    }
}