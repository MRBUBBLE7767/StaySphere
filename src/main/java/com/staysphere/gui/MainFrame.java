package com.staysphere.gui;

import com.staysphere.model.User;
import com.staysphere.service.HotelService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.ListIterator;

/**
 * The main window after login. It shows only the tabs that the user's role needs.
 *
 * COMPOSITE PATTERN (Week 10): a JFrame holds JPanels, and a JPanel can hold buttons,
 * labels AND other JPanels. A container is itself a component, so they can be nested.
 */
public class MainFrame extends JFrame {

    private final HotelService service;
    private final User user;
    private final JTabbedPane tabs = new JTabbedPane();
    private final ArrayList<BasePanel> panels = new ArrayList<BasePanel>();
    private final JTextArea notificationText = new JTextArea();
    private int notificationTab;
    private Thread checker;

    public MainFrame(HotelService service, User user) {
        super("StaySphere - " + user.getWelcomeMessage());    // DYNAMIC BINDING: the subclass's version runs
        this.service = service;
        this.user = user;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JLabel welcome = new JLabel(" " + user.getWelcomeMessage(), new IconProxy(new Color(90, 200, 150), 12), JLabel.LEFT);
        welcome.setForeground(Color.WHITE);
        welcome.setFont(new Font("SansSerif", Font.BOLD, 15));
        JButton logout = new JButton("Log out");
        logout.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { logout(); }
        });
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(30, 55, 95));
        header.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        header.add(welcome, BorderLayout.WEST);
        header.add(logout, BorderLayout.EAST);

        // Tabs depend on the role
        if (user.getRole() == User.Role.MANAGER) {
            addTab("Rooms", new RoomPanel(service, this));
            addTab("Front Desk", new FrontDeskPanel(service, this));
            addTab("Service Requests", new RequestPanel(service, this));
        } else if (user.getRole() == User.Role.STAFF) {
            addTab("My Tasks", new RequestPanel(service, this));
        } else {
            addTab("My Requests", new RequestPanel(service, this));
        }
        tabs.addTab("Notifications", buildNotificationTab());
        notificationTab = tabs.getTabCount() - 1;

        add(header, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);
        setSize(980, 560);
        setLocationRelativeTo(null);
        refreshAll();
        startNotificationChecker();
    }

    private void addTab(String title, BasePanel panel) {
        panels.add(panel);
        tabs.addTab(title, panel);
    }

    private JPanel buildNotificationTab() {
        notificationText.setEditable(false);
        notificationText.setFont(new Font("Monospaced", Font.PLAIN, 13));
        JButton markRead = new JButton("Mark all as read");
        markRead.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                service.markAllRead();
                refreshAll();
            }
        });
        JPanel p = new JPanel(new BorderLayout(5, 5));
        p.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        p.add(new JScrollPane(notificationText), BorderLayout.CENTER);
        p.add(markRead, BorderLayout.SOUTH);
        return p;
    }

    /** Reloads every tab. Called after any change. */
    public void refreshAll() {
        for (BasePanel panel : panels) {
            panel.refresh();       // each subclass runs its own refresh() (polymorphism)
        }
        // Show the newest message first: walk the list BACKWARDS with a ListIterator (Week 4)
        ArrayList<String> messages = service.getNotifications();
        StringBuffer text = new StringBuffer();
        ListIterator<String> it = messages.listIterator(messages.size());
        while (it.hasPrevious()) {
            text.append(it.previous()).append('\n');
        }
        notificationText.setText(text.toString());
        showUnread(service.countUnread(user.getId()));
    }

    private void showUnread(int unread) {
        tabs.setTitleAt(notificationTab, unread > 0 ? "Notifications (" + unread + ")" : "Notifications");
    }

    /**
     * MULTITHREADING (Week 8): a second thread checks for new messages every 3 seconds,
     * so the tab title updates even if someone else sends a message.
     * Only the GUI thread may change Swing components, so we use SwingUtilities.invokeLater.
     */
    private void startNotificationChecker() {
        final int userId = user.getId();
        checker = new Thread(new Runnable() {
            public void run() {
                while (!Thread.currentThread().isInterrupted()) {
                    final int unread = service.countUnread(userId);   // Database is synchronized
                    SwingUtilities.invokeLater(new Runnable() {
                        public void run() { showUnread(unread); }
                    });
                    try {
                        Thread.sleep(3000);
                    } catch (InterruptedException e) {
                        return;                  // logout stopped this thread
                    }
                }
            }
        });
        checker.setDaemon(true);                 // does not keep the program alive after closing
        checker.start();
    }

    private void logout() {
        checker.interrupt();
        service.logout();
        new LoginFrame(service).setVisible(true);
        dispose();
    }
}
