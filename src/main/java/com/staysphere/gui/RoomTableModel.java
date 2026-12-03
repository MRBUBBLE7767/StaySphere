package com.staysphere.gui;

import com.staysphere.model.Room;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;

/**
 * ADAPTER PATTERN (Week 14).
 * A JTable does not understand an ArrayList of Room objects. It only understands a "TableModel".
 * This class ADAPTS our list to the TableModel interface by answering JTable's questions.
 */
public class RoomTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {"Room", "Type", "Floor", "Price (AED)", "Status", "Amenities"};
    private ArrayList<Room> rooms = new ArrayList<Room>();

    public void setRooms(ArrayList<Room> rooms) {
        this.rooms = rooms;
        fireTableDataChanged();          // tells the JTable to repaint
    }

    public Room getRoomAt(int row) {
        return rooms.get(row);
    }

    @Override
    public int getRowCount() { return rooms.size(); }

    @Override
    public int getColumnCount() { return COLUMNS.length; }

    @Override
    public String getColumnName(int column) { return COLUMNS[column]; }

    @Override
    public Object getValueAt(int row, int column) {
        Room r = rooms.get(row);
        switch (column) {
            case 0:  return r.getNumber();
            case 1:  return r.getType();
            case 2:  return r.getFloor();
            case 3:  return r.getPricePerNight();
            case 4:  return r.getStatus();
            default: return String.join(", ", r.getAmenities());
        }
    }
}
