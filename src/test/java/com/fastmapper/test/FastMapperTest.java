package com.fastmapper.test;

import com.fastmapper.FastMapper;
import com.fastmapper.QueryBuilder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FastMapperTest {

    private Connection connection;

    // Test domain model defined as a Java 17+ Record
    public record User(long id, String name, String email, int age) {}

    @BeforeEach
    void setUp() throws SQLException {
        // Spin up an in-memory H2 database
        connection = DriverManager.getConnection("jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1", "sa", "");

        try (Statement stmt = connection.createStatement()) {
            stmt.execute("""
                CREATE TABLE users (
                    id BIGINT PRIMARY KEY,
                    name VARCHAR(255) NOT NULL,
                    email VARCHAR(255) NOT NULL,
                    age INT NOT NULL
                );
            """);

            stmt.execute("""
                INSERT INTO users (id, name, email, age) VALUES
                (1, 'Alice Smith', 'alice@example.com', 28),
                (2, 'Bob Jones', 'bob@example.com', 35),
                (3, 'Charlie Brown', 'charlie@example.com', 22);
            """);
        }
    }

    @AfterEach
    void tearDown() throws SQLException {
        if (connection != null && !connection.isClosed()) {
            try (Statement stmt = connection.createStatement()) {
                stmt.execute("DROP TABLE users");
            }
            connection.close();
        }
    }

    @Test
    @DisplayName("Should map ResultSet directly into User records")
    void testDirectResultSetMapping() throws SQLException {
        try (Statement stmt = connection.createStatement();
             var rs = stmt.executeQuery("SELECT * FROM users WHERE age > 25 ORDER BY id ASC")) {

            List<User> users = FastMapper.of(User.class).mapResultSet(rs);

            assertEquals(2, users.size());
            assertEquals(new User(1, "Alice Smith", "alice@example.com", 28), users.get(0));
            assertEquals(new User(2, "Bob Jones", "bob@example.com", 35), users.get(1));
        }
    }

    @Test
    @DisplayName("Should build and execute query using QueryBuilder")
    void testQueryBuilderExecution() throws SQLException {
        List<User> results = QueryBuilder.selectFrom(User.class, "users")
                .where("age = ?", 22)
                .execute(connection);

        assertEquals(1, results.size());
        User user = results.get(0);

        assertEquals(3, user.id());
        assertEquals("Charlie Brown", user.name());
        assertEquals("charlie@example.com", user.email());
        assertEquals(22, user.age());
    }
}
