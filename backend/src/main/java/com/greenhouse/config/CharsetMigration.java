package com.greenhouse.config;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class CharsetMigration implements CommandLineRunner {
    @PersistenceContext
    private EntityManager em;

    @Override
    public void run(String... args) {
        try {
            String alter = "ALTER TABLE species " +
                    "MODIFY COLUMN name VARCHAR(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci, " +
                    "MODIFY COLUMN description VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci, " +
                    "MODIFY COLUMN imageUrl VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci, " +
                    "MODIFY COLUMN type VARCHAR(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci";
            em.createNativeQuery(alter).executeUpdate();
            System.out.println("[Migration] species columns converted to utf8mb4_unicode_ci");
        } catch (Exception e) {
            System.out.println("[Migration] species conversion skipped: " + e.getMessage());
        }

        // Ensure zones table uses utf8mb4 for Chinese display
        try {
            String alterZones = "ALTER TABLE zones " +
                    "MODIFY COLUMN name VARCHAR(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci, " +
                    "MODIFY COLUMN description VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci";
            em.createNativeQuery(alterZones).executeUpdate();
            System.out.println("[Migration] zones columns converted to utf8mb4_unicode_ci");
        } catch (Exception e) {
            System.out.println("[Migration] zones conversion skipped: " + e.getMessage());
        }

        // Ensure devices table name column uses utf8mb4
        try {
            String alterDevices = "ALTER TABLE devices " +
                    "MODIFY COLUMN name VARCHAR(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci, " +
                    "MODIFY COLUMN model VARCHAR(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci, " +
                    "MODIFY COLUMN serialNo VARCHAR(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci";
            em.createNativeQuery(alterDevices).executeUpdate();
            System.out.println("[Migration] devices columns converted to utf8mb4_unicode_ci");
        } catch (Exception e) {
            System.out.println("[Migration] devices conversion skipped: " + e.getMessage());
        }

        try {
            var rows = em.createNativeQuery("SHOW FULL COLUMNS FROM species").getResultList();
            System.out.println("[Migration] species columns after conversion:");
            for (Object row : rows) {
                Object[] c = (Object[]) row;
                // Fields: Field, Type, Collation, Null, Key, Default, Extra, Privileges, Comment
                System.out.println("  " + c[0] + " | " + c[1] + " | collation=" + c[2]);
            }
        } catch (Exception e) {
            System.out.println("[Migration] SHOW FULL COLUMNS failed: " + e.getMessage());
        }

        try {
            var rows = em.createNativeQuery("SHOW FULL COLUMNS FROM zones").getResultList();
            System.out.println("[Migration] zones columns after conversion:");
            for (Object row : rows) {
                Object[] c = (Object[]) row;
                System.out.println("  " + c[0] + " | " + c[1] + " | collation=" + c[2]);
            }
        } catch (Exception e) {
            System.out.println("[Migration] SHOW FULL COLUMNS for zones failed: " + e.getMessage());
        }

        try {
            var rows = em.createNativeQuery("SHOW FULL COLUMNS FROM devices").getResultList();
            System.out.println("[Migration] devices columns after conversion:");
            for (Object row : rows) {
                Object[] c = (Object[]) row;
                System.out.println("  " + c[0] + " | " + c[1] + " | collation=" + c[2]);
            }
        } catch (Exception e) {
            System.out.println("[Migration] SHOW FULL COLUMNS for devices failed: " + e.getMessage());
        }
    }
}