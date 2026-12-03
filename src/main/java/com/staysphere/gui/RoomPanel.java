package com.staysphere.gui;

import com.staysphere.model.HotelException;
import com.staysphere.model.Room;
import com.staysphere.service.HotelService;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;

/** Manager tab: see all rooms, add a room, change a room's status. */
public class RoomPanel extends BasePanel {

    private final RoomTableModel model = new RoomTableModel();     // the ADAPTER
    private final JTable table = new JTable(model);
    private final JLabel summary = new JLabel();

    public RoomPanel(HotelService service, MainFrame frame) {
        super(service, frame);
        JPanel buttons = new JPanel();
        buttons.add(button("Add Room", new ActionListener() {
            public void actionPerformed(ActionEvent e) { addRoom(); }
        }));
        buttons.add(button("Change Status", new ActionListener() {
            public void actionPerformed(ActionEvent e) { changeStatus(); }
        }));
        add(summary, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);   // JScrollPane = DECORATOR pattern inside Swing
        add(buttons, BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        ArrayList<Room> rooms = service.getRooms();
        model.setRooms(rooms);
        // Count rooms per status in an int array. Index = position of the status in the enum.
        Room.Status[] all = Room.Status.values();
        int[] counts = new int[all.length];
        for (Room r : rooms) {
            counts[r.getStatus().ordinal()]++;
        }
        String text = "Rooms: " + rooms.size();
        for (int i = 0; i < all.length; i++) {
            text += "   |   " + all[i] + ": " + counts[i];
        }
        summary.setText(text);
    }

    private void addRoom() {
        JTextField number = new JTextField();
        JComboBox<Room.Type> type = new JComboBox<Room.Type>(Room.Type.values());
        JTextField floor = new JTextField("1");
        JPanel form = new JPanel(new GridLayout(3, 2, 6, 6));
        form.add(new JLabel("Room number:"));
        form.add(number);
        form.add(new JLabel("Type:"));
        form.add(type);
        form.add(new JLabel("Floor:"));
        form.add(floor);
        if (askForm(form, "Add Room")) {
            try {
                int f = Integer.parseInt(floor.getText().trim());   // may throw NumberFormatException
                service.addRoom(number.getText(), (Room.Type) type.getSelectedItem(), f);
                frame.refreshAll();
            } catch (NumberFormatException ex) {
                showError("Floor must be a whole number.");
            } catch (HotelException ex) {
                showError(ex.getMessage());
            }
        }
    }

    private void changeStatus() {
        int row = table.getSelectedRow();
        if (row < 0) {
            showError("Please select a room first.");
            return;
        }
        Room room = model.getRoomAt(row);
        JComboBox<Room.Status> box = new JComboBox<Room.Status>(Room.Status.values());
        if (askForm(box, "New status for Room " + room.getNumber())) {
            try {
                service.changeRoomStatus(room, (Room.Status) box.getSelectedItem());
                frame.refreshAll();
            } catch (HotelException ex) {
                showError(ex.getMessage());
            }
        }
    }
}
