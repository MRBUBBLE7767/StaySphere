package com.staysphere.gui;

import com.staysphere.service.HotelService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.event.ActionListener;

/**
 * Parent class for every tab. Holds the shared things so each tab stays short.
 * Every tab must write its own refresh() (abstract method).
 */
public abstract class BasePanel extends JPanel {

    protected final HotelService service;
    protected final MainFrame frame;

    protected BasePanel(HotelService service, MainFrame frame) {
        super(new BorderLayout(8, 8));      // Layout manager = STRATEGY pattern inside Swing
        this.service = service;
        this.frame = frame;
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
    }

    /** Reload the data shown in this tab. */
    public abstract void refresh();

    /** Makes a button and registers its listener (delegation event model, Week 9). */
    protected JButton button(String text, ActionListener listener) {
        JButton b = new JButton(text);
        b.addActionListener(listener);
        return b;
    }

    protected void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    /** Shows a small form in a pop-up. Returns true if the user pressed OK. */
    protected boolean askForm(Object form, String title) {
        return JOptionPane.showConfirmDialog(this, form, title, JOptionPane.OK_CANCEL_OPTION)
                == JOptionPane.OK_OPTION;
    }
}
