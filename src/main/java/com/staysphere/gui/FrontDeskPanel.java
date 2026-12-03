package com.staysphere.gui;

import com.staysphere.model.HotelException;
import com.staysphere.model.Reservation;
import com.staysphere.model.Room;
import com.staysphere.model.User;
import com.staysphere.service.HotelService;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.Vector;

/** Manager tab: register guests, check guests in and out. */
public class FrontDeskPanel extends BasePanel {

    private final DefaultTableModel guestModel =
            new DefaultTableModel(new String[]{"ID", "Guest name", "Username"}, 0);
    private final DefaultTableModel stayModel =
            new DefaultTableModel(new String[]{"Guest", "Room", "Check-in", "Check-out", "Nights"}, 0);
    private final JTable stayTable = new JTable(stayModel);
    private ArrayList<Reservation> stays = new ArrayList<Reservation>();

    public FrontDeskPanel(HotelService service, MainFrame frame) {
        super(service, frame);
        JTable guestTable = new JTable(guestModel);
        guestTable.setDefaultEditor(Object.class, null);     // tables are read-only
        stayTable.setDefaultEditor(Object.class, null);
        JScrollPane guestScroll = new JScrollPane(guestTable);
        guestScroll.setBorder(BorderFactory.createTitledBorder("All guests"));
        JScrollPane stayScroll = new JScrollPane(stayTable);
        stayScroll.setBorder(BorderFactory.createTitledBorder("Guests in the hotel now"));

        JPanel tables = new JPanel(new GridLayout(1, 2, 10, 10));   // a panel inside a panel = COMPOSITE
        tables.add(guestScroll);
        tables.add(stayScroll);

        JPanel buttons = new JPanel();
        buttons.add(button("Register Guest", new ActionListener() {
            public void actionPerformed(ActionEvent e) { registerGuest(); }
        }));
        buttons.add(button("Check In", new ActionListener() {
            public void actionPerformed(ActionEvent e) { checkIn(); }
        }));
        buttons.add(button("Check Out", new ActionListener() {
            public void actionPerformed(ActionEvent e) { checkOut(); }
        }));
        add(tables, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        guestModel.setRowCount(0);
        for (User g : service.getGuests()) {
            Vector<Object> row = new Vector<Object>();     // Vector (Week 4): one table row
            row.add(g.getId());
            row.add(g.getName());
            row.add(g.getUsername());
            guestModel.addRow(row);
        }
        stays = service.getActiveStays();
        stayModel.setRowCount(0);
        for (Reservation s : stays) {
            stayModel.addRow(new Object[]{s.getGuestName(), s.getRoomNumber(),
                    s.getCheckIn(), s.getCheckOut(), s.getNights()});
        }
    }

    private void registerGuest() {
        JTextField name = new JTextField();
        JTextField username = new JTextField();
        JPasswordField password = new JPasswordField("Guest@123");
        JPanel form = new JPanel(new GridLayout(3, 2, 6, 6));
        form.add(new JLabel("Full name:"));
        form.add(name);
        form.add(new JLabel("Username:"));
        form.add(username);
        form.add(new JLabel("Password:"));
        form.add(password);
        if (askForm(form, "Register Guest")) {
            try {
                service.registerGuest(name.getText(), username.getText(), new String(password.getPassword()));
                frame.refreshAll();
            } catch (HotelException ex) {
                showError(ex.getMessage());
            }
        }
    }

    private void checkIn() {
        ArrayList<Room> freeRooms = service.getAvailableRooms();
        if (freeRooms.isEmpty()) {
            showError("No room is AVAILABLE right now.");
            return;
        }
        JComboBox<User> guestBox = new JComboBox<User>(service.getGuests().toArray(new User[0]));
        JComboBox<Room> roomBox = new JComboBox<Room>(freeRooms.toArray(new Room[0]));
        JTextField nights = new JTextField("2");
        JPanel form = new JPanel(new GridLayout(3, 2, 6, 6));
        form.add(new JLabel("Guest:"));
        form.add(guestBox);
        form.add(new JLabel("Room:"));
        form.add(roomBox);
        form.add(new JLabel("Nights:"));
        form.add(nights);
        if (askForm(form, "Check In")) {
            try {
                service.checkIn((User) guestBox.getSelectedItem(), (Room) roomBox.getSelectedItem(),
                        Integer.parseInt(nights.getText().trim()));
                frame.refreshAll();
            } catch (NumberFormatException ex) {
                showError("Nights must be a whole number.");
            } catch (HotelException ex) {
                showError(ex.getMessage());
            }
        }
    }

    private void checkOut() {
        int row = stayTable.getSelectedRow();
        if (row < 0) {
            showError("Select a guest in the right-hand table first.");
            return;
        }
        try {
            String bill = service.checkOut(stays.get(row));
            JOptionPane.showMessageDialog(this, bill, "Bill", JOptionPane.INFORMATION_MESSAGE);
            frame.refreshAll();
        } catch (HotelException ex) {
            showError(ex.getMessage());
        }
    }
}
