package tvmis_villegas.ui;

import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;
import tvmis_villegas.model.PersonnelRegistration;

/**
 * Table model for the Personnel Approval requester JTable.
 * Wraps a list of {@link PersonnelRegistration} objects and provides
 * the 10 columns required by the specification.
 */
public class PersonnelTableModel extends AbstractTableModel {

    private static final long serialVersionUID = 1L;

    private static final String[] COLUMN_NAMES = {
        "Request ID", "Employee ID", "Full Name", "Position",
        "LTO Office", "Official Email", "Contact Number", "Username",
        "Registration Date", "Account Status", "Actions"
    };

    private static final Class<?>[] COLUMN_CLASSES = {
        Integer.class, Integer.class, String.class, String.class,
        String.class, String.class, String.class, String.class,
        String.class, String.class, Object.class
    };

    private final List<PersonnelRegistration> rows = new ArrayList<>();

    public PersonnelTableModel() {
    }

    public void setData(List<PersonnelRegistration> data) {
        rows.clear();
        if (data != null) {
            rows.addAll(data);
        }
        fireTableDataChanged();
    }

    public void addRow(PersonnelRegistration row) {
        rows.add(row);
        fireTableRowsInserted(rows.size() - 1, rows.size() - 1);
    }

    public void clear() {
        rows.clear();
        fireTableDataChanged();
    }

    public PersonnelRegistration getRow(int rowIndex) {
        return rows.get(rowIndex);
    }

    public List<PersonnelRegistration> getAllRows() {
        return new ArrayList<>(rows);
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMN_NAMES.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMN_NAMES[column];
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        return COLUMN_CLASSES[columnIndex];
    }

    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        return false;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        PersonnelRegistration r = rows.get(rowIndex);
        switch (columnIndex) {
            case 0: return r.getRequestId();
            case 1: return r.getEmployeeId();
            case 2: return r.getFullName();
            case 3: return r.getPosition();
            case 4: return r.getLtoOffice();
            case 5: return r.getOfficialEmail();
            case 6: return r.getContactNumber();
            case 7: return r.getUsername();
            case 8: return r.getRegistrationDate() != null
                ? new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm").format(r.getRegistrationDate()) : "—";
            case 9: return r.getAccountStatus();
            case 10: return null; // Actions column — rendered by inline button renderer
            default: return null;
        }
    }
}
