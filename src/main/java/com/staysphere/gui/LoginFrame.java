package com.staysphere.gui;

import com.staysphere.model.HotelException;
import com.staysphere.model.User;
import com.staysphere.service.HotelService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/** The first window: type a username and password, or pick a demo account. */
public class LoginFrame extends JFrame {

    // 2-D array: {label shown in the list, username, password}
    private static final String[][] DEMO_ACCOUNTS = {
        {"-- choose a demo account --", "", ""},
        {"Manager - Layla", "manager", "Manager@123"},
        {"Housekeeping - Maria", "hk.maria", "Staff@123"},
        {"Maintenance - Ahmed", "mt.ahmed", "Staff@123"},
        {"Guest - Sara (Room 203)", "guest.sara", "Guest@123"}
    };

    private final HotelService service;
    private final JTextField usernameField = new JTextField(15);
    private final JPasswordField passwordField = new JPasswordField(15);
    private final JLabel message = new JLabel(" ");

    public LoginFrame(HotelService service) {
        super("StaySphere - Login");
        this.service = service;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JLabel title = new JLabel("  StaySphere Hotel", new IconProxy(new Color(90, 200, 150), 16), JLabel.LEFT);
        title.setFont(new Font("SansSerif", Font.BOLD, 20));
        title.setForeground(Color.WHITE);
        JPanel header = new JPanel();
        header.setBackground(new Color(30, 55, 95));
        header.add(title);

        final JComboBox<String> demoBox = new JComboBox<String>();
        for (String[] account : DEMO_ACCOUNTS) {
            demoBox.addItem(account[0]);
        }
        // ANONYMOUS CLASS listener: fills in the fields when a demo account is picked
        demoBox.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                int i = demoBox.getSelectedIndex();
                usernameField.setText(DEMO_ACCOUNTS[i][1]);
                passwordField.setText(DEMO_ACCOUNTS[i][2]);
            }
        });

        JButton loginButton = new JButton("Log in");
        LoginAction action = new LoginAction();      // object of the INNER CLASS below
        loginButton.addActionListener(action);
        passwordField.addActionListener(action);     // pressing Enter also logs in

        JPanel form = new JPanel(new GridLayout(4, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(15, 25, 5, 25));
        form.add(new JLabel("Username:"));
        form.add(usernameField);
        form.add(new JLabel("Password:"));
        form.add(passwordField);
        form.add(new JLabel("Demo account:"));
        form.add(demoBox);
        form.add(new JLabel(""));
        form.add(loginButton);

        message.setForeground(Color.RED);
        message.setBorder(BorderFactory.createEmptyBorder(0, 25, 10, 25));
        add(header, BorderLayout.NORTH);
        add(form, BorderLayout.CENTER);
        add(message, BorderLayout.SOUTH);
        setSize(440, 270);
        setLocationRelativeTo(null);       // centre of the screen
    }

    /** INNER CLASS (Week 6): it can use the private fields of LoginFrame directly. */
    private class LoginAction implements ActionListener {
        public void actionPerformed(ActionEvent e) {
            try {
                User user = service.login(usernameField.getText(), new String(passwordField.getPassword()));
                new MainFrame(service, user).setVisible(true);
                dispose();                 // close the login window
            } catch (HotelException ex) {
                message.setText(ex.getMessage());
                passwordField.setText("");
            }
        }
    }
}
