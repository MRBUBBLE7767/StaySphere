package com.staysphere;

import com.staysphere.db.Database;
import com.staysphere.gui.LoginFrame;
import com.staysphere.patterns.NotificationSender;
import com.staysphere.patterns.RequestObserver;
import com.staysphere.service.HotelService;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.io.File;

/** Program starts here. It connects all the parts and opens the login window. */
public class Main {

    public static void main(String[] args) {
        // Turn on "assert" checks for all our classes (same as running java with -ea).
        Main.class.getClassLoader().setDefaultAssertionStatus(true);
        try {
            Database db = Database.getInstance();          // SINGLETON
            db.open("data");

            // DECORATOR: messages go to the database AND to data/activity.log
            NotificationSender sender = new NotificationSender.LogFileDecorator(
                    new NotificationSender.DatabaseSender(db), new File("data", "activity.log"));

            final HotelService service = new HotelService(db, sender);
            service.addObserver(new RequestObserver.NotificationObserver(db, sender));   // OBSERVER

            // Swing windows must be created on the GUI thread (the Event Dispatch Thread)
            SwingUtilities.invokeLater(new Runnable() {
                public void run() {
                    new LoginFrame(service).setVisible(true);
                }
            });
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(null, "StaySphere could not start:\n" + e.getMessage());
        }
    }
}
