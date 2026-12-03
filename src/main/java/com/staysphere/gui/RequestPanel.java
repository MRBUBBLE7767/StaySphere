package com.staysphere.gui;

import com.staysphere.model.HotelException;
import com.staysphere.model.Reservation;
import com.staysphere.model.Room;
import com.staysphere.model.ServiceRequest;
import com.staysphere.model.StaffMember;
import com.staysphere.model.User;
import com.staysphere.patterns.Command;
import com.staysphere.patterns.RequestVisitor;
import com.staysphere.service.HotelService;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;

/**
 * One tab used by ALL roles. It shows different buttons for each role:
 *   Guest   -> New Request
 *   Manager -> New Request, Assign Staff, Change Priority, Undo
 *   Staff   -> Start Task, Complete Task
 */
public class RequestPanel extends BasePanel {

    private final DefaultTableModel model = new DefaultTableModel(new String[]{
        "Ref", "Room", "Type", "Department", "Priority", "Status", "Assigned to", "Description"}, 0);
    private final JTable table = new JTable(model);
    private final JLabel info = new JLabel(" ");
    private ArrayList<ServiceRequest> requests = new ArrayList<ServiceRequest>();

    public RequestPanel(HotelService service, MainFrame frame) {
        super(service, frame);
        table.setDefaultEditor(Object.class, null);       // cells cannot be edited
        table.getColumnModel().getColumn(2).setPreferredWidth(120);   // wider Type column
        table.getColumnModel().getColumn(7).setPreferredWidth(240);   // wider Description column
        JPanel buttons = new JPanel();
        User.Role role = service.getCurrentUser().getRole();
        if (role != User.Role.STAFF) {
            buttons.add(button("New Request", new ActionListener() {
                public void actionPerformed(ActionEvent e) { newRequest(); }
            }));
        }
        if (role == User.Role.MANAGER) {
            buttons.add(button("Assign Staff", new ActionListener() {
                public void actionPerformed(ActionEvent e) { assign(); }
            }));
            buttons.add(button("Change Priority", new ActionListener() {
                public void actionPerformed(ActionEvent e) { changePriority(); }
            }));
            buttons.add(button("Undo", new ActionListener() {
                public void actionPerformed(ActionEvent e) { undo(); }
            }));
        }
        if (role == User.Role.STAFF) {
            buttons.add(button("Start Task", new ActionListener() {
                public void actionPerformed(ActionEvent e) { updateTask(ServiceRequest.Status.IN_PROGRESS); }
            }));
            buttons.add(button("Complete Task", new ActionListener() {
                public void actionPerformed(ActionEvent e) { updateTask(ServiceRequest.Status.COMPLETED); }
            }));
        }
        add(info, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        requests = service.getRequests();
        model.setRowCount(0);
        RequestVisitor.OpenWorkCounter counter = new RequestVisitor.OpenWorkCounter();   // the VISITOR
        for (ServiceRequest r : requests) {
            r.accept(counter);
            model.addRow(new Object[]{r.getReference(), r.getRoomNumber(), r.getType(), r.getDepartment(),
                    r.getPriority(), r.getStatus(), r.getStaffName(), r.getDescription()});
        }
        User me = service.getCurrentUser();
        if (me.getRole() == User.Role.GUEST) {
            Reservation stay = service.getStayOf(me.getId());
            info.setText(stay == null ? "You are not checked in."
                    : "Your room: " + stay.getRoomNumber() + "   |   Check-out: " + stay.getCheckOut());
        } else {
            info.setText(counter.summary());
        }
    }

    /** Returns the selected request, or null (and a message) if no row is selected. */
    private ServiceRequest selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            showError("Please select a request in the table first.");
            return null;
        }
        return requests.get(row);
    }

    private void newRequest() {
        ArrayList<Room> rooms = new ArrayList<Room>();
        User me = service.getCurrentUser();
        if (me.getRole() == User.Role.GUEST) {
            Reservation stay = service.getStayOf(me.getId());
            for (Room r : service.getRooms()) {
                if (stay != null && r.getId() == stay.getRoomId()) {
                    rooms.add(r);                 // a guest can only pick their own room
                }
            }
        } else {
            rooms = service.getRooms();
        }
        if (rooms.isEmpty()) {
            showError("You need to be checked in to a room to ask for help.");
            return;
        }
        JComboBox<Room> roomBox = new JComboBox<Room>(rooms.toArray(new Room[0]));
        JComboBox<ServiceRequest.Type> typeBox = new JComboBox<ServiceRequest.Type>(ServiceRequest.Type.values());
        JTextField description = new JTextField(22);
        JPanel form = new JPanel(new GridLayout(3, 2, 6, 6));
        form.add(new JLabel("Room:"));
        form.add(roomBox);
        form.add(new JLabel("What do you need?"));
        form.add(typeBox);
        form.add(new JLabel("Details:"));
        form.add(description);
        if (askForm(form, "New Request")) {
            try {
                ServiceRequest r = service.submitRequest((ServiceRequest.Type) typeBox.getSelectedItem(),
                        (Room) roomBox.getSelectedItem(), description.getText());
                JOptionPane.showMessageDialog(this, r.getReference() + " created. Priority: " + r.getPriority());
                frame.refreshAll();
            } catch (HotelException ex) {
                showError(ex.getMessage());
            }
        }
    }

    private void assign() {
        ServiceRequest r = selected();
        if (r == null) return;
        ArrayList<StaffMember> staff = service.getStaffFor(r);    // least busy first
        JComboBox<StaffMember> box = new JComboBox<StaffMember>(staff.toArray(new StaffMember[0]));
        JPanel form = new JPanel(new GridLayout(2, 1, 6, 6));
        form.add(new JLabel("Recommended (least busy): " + (staff.isEmpty() ? "nobody" : staff.get(0).getName())));
        form.add(box);
        if (!staff.isEmpty() && askForm(form, "Assign " + r.getReference())) {
            try {
                service.assign(r, (StaffMember) box.getSelectedItem());
                frame.refreshAll();
            } catch (HotelException ex) {
                showError(ex.getMessage());
            }
        }
    }

    private void changePriority() {
        ServiceRequest r = selected();
        if (r == null) return;
        JComboBox<ServiceRequest.Priority> box = new JComboBox<ServiceRequest.Priority>(ServiceRequest.Priority.values());
        box.setSelectedItem(r.getPriority());
        if (askForm(box, "New priority for " + r.getReference())) {
            try {
                service.run(new Command.ChangePriority(service, r.getId(),
                        (ServiceRequest.Priority) box.getSelectedItem()));   // the COMMAND
                frame.refreshAll();
            } catch (HotelException ex) {
                showError(ex.getMessage());
            }
        }
    }

    private void undo() {
        try {
            JOptionPane.showMessageDialog(this, "Undone: " + service.undoLast());
            frame.refreshAll();
        } catch (HotelException ex) {
            showError(ex.getMessage());
        }
    }

    private void updateTask(ServiceRequest.Status next) {
        ServiceRequest r = selected();
        if (r == null) return;
        try {
            service.updateMyTask(r, next);
            frame.refreshAll();
        } catch (HotelException ex) {
            showError(ex.getMessage());
        }
    }
}
