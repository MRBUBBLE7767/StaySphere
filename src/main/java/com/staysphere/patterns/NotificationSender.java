package com.staysphere.patterns;

import com.staysphere.db.Database;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;

/**
 * DECORATOR PATTERN (Week 10).
 * DatabaseSender saves a message in the database.
 * LogFileDecorator "wraps" another sender and ADDS one more job: writing the message to a text file.
 * Both have the same interface, so the rest of the program does not know which one it is using.
 */
public interface NotificationSender {

    void send(int userId, String message);

    /** The basic sender: saves the message in the notifications table. */
    class DatabaseSender implements NotificationSender {
        private final Database db;

        public DatabaseSender(Database db) {
            this.db = db;
        }

        @Override
        public void send(int userId, String message) {
            db.saveNotification(userId, message);
        }
    }

    /** The decorator: does the wrapped job, then also appends a line to a log file (file handling, Week 11). */
    class LogFileDecorator implements NotificationSender {
        private final NotificationSender wrapped;
        private final File logFile;

        public LogFileDecorator(NotificationSender wrapped, File logFile) {
            this.wrapped = wrapped;
            this.logFile = logFile;
        }

        @Override
        public synchronized void send(int userId, String message) {
            wrapped.send(userId, message);                                       // 1. original job
            try (PrintWriter out = new PrintWriter(new FileWriter(logFile, true))) { // 2. extra job (true = append)
                out.println(LocalDateTime.now().withNano(0) + " | to user " + userId + " | " + message);
            } catch (IOException e) {
                System.out.println("Could not write log file: " + e.getMessage());
            }
        }
    }
}
