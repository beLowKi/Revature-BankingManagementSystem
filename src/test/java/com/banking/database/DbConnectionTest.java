package com.banking.database;

import java.sql.Connection;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.fail;
import org.junit.jupiter.api.Test;

/**
 * Test suite for {@link DbConnection}
 */
public class DbConnectionTest {
    
    @Test
    void testConnection() {
        try (Connection conn = DbConnection.get();) {

            assertNotNull(conn);
            assertFalse(conn.isClosed());
            
        } catch (Exception e) {
            fail("Exception thrown: " + e.getMessage());
        } 
    }
    
}
