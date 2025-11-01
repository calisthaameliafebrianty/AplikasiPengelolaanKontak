package aplikasipengelolaankontak;

import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.util.List;
import java.io.File;
import static javax.swing.WindowConstants.EXIT_ON_CLOSE;

public class ContactApp extends JFrame {
    private JTextField txtName, txtPhone, txtSearch;
    private JComboBox<String> cbCategory;
    private JTextArea txtNotes;
    private JButton btnAdd, btnEdit, btnDelete, btnClear, btnSearch, btnExport, btnImport;
    private JTable table;
    private DefaultTableModel tableModel;
    private Database db;
    private int selectedId = -1;

    private final String[] categories = {"Keluarga", "Teman", "Kerja", "Lainnya"};

    public ContactApp() {
        super("Aplikasi Pengelolaan Kontak");
        db = new Database();
        initComponents();
        loadTable(db.getAllContacts());
        setSize(900,600);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
    }

    private void initComponents() {
        // Left panel - form
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6,6,6,6);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0; gbc.gridy = 0;
        form.add(new JLabel("Nama:"), gbc);
        gbc.gridx = 1;
        txtName = new JTextField(20);
        form.add(txtName, gbc);

        gbc.gridx = 0; gbc.gridy++;
        form.add(new JLabel("Nomor Telepon:"), gbc);
        gbc.gridx = 1;
        txtPhone = new JTextField(20);
        form.add(txtPhone, gbc);

        gbc.gridx = 0; gbc.gridy++;
        form.add(new JLabel("Kategori:"), gbc);
        gbc.gridx = 1;
        cbCategory = new JComboBox<>(categories);
        form.add(cbCategory, gbc);

        gbc.gridx = 0; gbc.gridy++;
        form.add(new JLabel("Catatan:"), gbc);
        gbc.gridx = 1;
        txtNotes = new JTextArea(4, 20);
        txtNotes.setLineWrap(true);
        txtNotes.setWrapStyleWord(true);
        form.add(new JScrollPane(txtNotes), gbc);

        gbc.gridx = 0; gbc.gridy++;
        gbc.gridwidth = 2;
        JPanel btns = new JPanel();
        btnAdd = new JButton("Tambah");
        btnEdit = new JButton("Edit");
        btnDelete = new JButton("Hapus");
        btnClear = new JButton("Bersihkan");
        btns.add(btnAdd); btns.add(btnEdit); btns.add(btnDelete); btns.add(btnClear);
        form.add(btns, gbc);

        // Right panel - table & search
        JPanel right = new JPanel(new BorderLayout(8,8));
        JPanel topSearch = new JPanel();
        txtSearch = new JTextField(25);
        btnSearch = new JButton("Cari");
        topSearch.add(new JLabel("Cari (nama/telepon):"));
        topSearch.add(txtSearch);
        topSearch.add(btnSearch);

        // table
        tableModel = new DefaultTableModel(new Object[]{"ID","Nama","Telepon","Kategori","Catatan"},0) {
            public boolean isCellEditable(int row, int column){ return false; }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        // hide ID column width small
        table.getColumnModel().getColumn(0).setMinWidth(40);
        table.getColumnModel().getColumn(0).setMaxWidth(60);

        right.add(topSearch, BorderLayout.NORTH);
        right.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel bottomRight = new JPanel();
        btnExport = new JButton("Export CSV");
        btnImport = new JButton("Import CSV");
        bottomRight.add(btnExport);
        bottomRight.add(btnImport);
        right.add(bottomRight, BorderLayout.SOUTH);

        // layout main
        getContentPane().setLayout(new BorderLayout(8,8));
        JPanel leftWrap = new JPanel(new BorderLayout());
        leftWrap.add(form, BorderLayout.NORTH);
        getContentPane().add(leftWrap, BorderLayout.WEST);
        getContentPane().add(right, BorderLayout.CENTER);

        // listeners
        btnAdd.addActionListener(e -> onAdd());
        btnEdit.addActionListener(e -> onEdit());
        btnDelete.addActionListener(e -> onDelete());
        btnClear.addActionListener(e -> clearForm());
        btnSearch.addActionListener(e -> onSearch());
        txtSearch.addActionListener(e -> onSearch());

        table.getSelectionModel().addListSelectionListener(e -> onTableSelect());

        btnExport.addActionListener(e -> onExport());
        btnImport.addActionListener(e -> onImport());

        // initially disable edit and delete
        btnEdit.setEnabled(false);
        btnDelete.setEnabled(false);
    }

    private void loadTable(List<Contact> list) {
        tableModel.setRowCount(0);
        for (Contact c : list) {
            tableModel.addRow(new Object[]{c.getId(), c.getName(), c.getPhone(), c.getCategory(), c.getNotes()});
        }
    }

    private void onAdd() {
        String name = txtName.getText().trim();
        String phone = txtPhone.getText().trim();
        String category = cbCategory.getSelectedItem().toString();
        String notes = txtNotes.getText().trim();

        String err = validateInput(name, phone);
        if (!err.isEmpty()) {
            JOptionPane.showMessageDialog(this, err, "Validasi", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Contact c = new Contact(name, phone, category, notes);
        int id = db.insertContact(c);
        if (id > 0) {
            JOptionPane.showMessageDialog(this, "Kontak ditambahkan.");
            clearForm();
            loadTable(db.getAllContacts());
        } else {
            JOptionPane.showMessageDialog(this, "Gagal menambah kontak.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onEdit() {
        if (selectedId == -1) return;
        String name = txtName.getText().trim();
        String phone = txtPhone.getText().trim();
        String category = cbCategory.getSelectedItem().toString();
        String notes = txtNotes.getText().trim();

        String err = validateInput(name, phone);
        if (!err.isEmpty()) {
            JOptionPane.showMessageDialog(this, err, "Validasi", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Contact c = new Contact(selectedId, name, phone, category, notes);
        if (db.updateContact(c)) {
            JOptionPane.showMessageDialog(this, "Kontak diperbarui.");
            clearForm();
            loadTable(db.getAllContacts());
        } else {
            JOptionPane.showMessageDialog(this, "Gagal memperbarui kontak.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onDelete() {
        if (selectedId == -1) return;
        int ok = JOptionPane.showConfirmDialog(this, "Hapus kontak terpilih?", "Konfirmasi", JOptionPane.YES_NO_OPTION);
        if (ok == JOptionPane.YES_OPTION) {
            if (db.deleteContact(selectedId)) {
                JOptionPane.showMessageDialog(this, "Kontak dihapus.");
                clearForm();
                loadTable(db.getAllContacts());
            } else {
                JOptionPane.showMessageDialog(this, "Gagal menghapus kontak.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void onSearch() {
        String k = txtSearch.getText().trim();
        if (k.isEmpty()) {
            loadTable(db.getAllContacts());
        } else {
            loadTable(db.searchContacts(k));
        }
    }

    private void onTableSelect() {
        int r = table.getSelectedRow();
        if (r >= 0) {
            selectedId = (int) tableModel.getValueAt(r, 0);
            txtName.setText((String) tableModel.getValueAt(r, 1));
            txtPhone.setText((String) tableModel.getValueAt(r, 2));
            cbCategory.setSelectedItem((String) tableModel.getValueAt(r, 3));
            txtNotes.setText((String) tableModel.getValueAt(r, 4));
            btnEdit.setEnabled(true);
            btnDelete.setEnabled(true);
        }
    }

    private void clearForm() {
        selectedId = -1;
        txtName.setText("");
        txtPhone.setText("");
        cbCategory.setSelectedIndex(0);
        txtNotes.setText("");
        table.clearSelection();
        btnEdit.setEnabled(false);
        btnDelete.setEnabled(false);
    }

    private String validateInput(String name, String phone) {
        if (name.isEmpty()) return "Nama harus diisi.";
        if (phone.isEmpty()) return "Nomor telepon harus diisi.";
        if (!phone.matches("\\d+")) return "Nomor telepon hanya boleh berisi angka.";
        if (phone.length() < 6 || phone.length() > 15) return "Panjang nomor telepon harus antara 6 sampai 15 digit.";
        return "";
    }

    private void onExport() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Simpan CSV");
        int r = fc.showSaveDialog(this);
        if (r == JFileChooser.APPROVE_OPTION) {
            File f = fc.getSelectedFile();
            boolean ok = db.exportToCSV(f.getAbsolutePath());
            if (ok) JOptionPane.showMessageDialog(this, "Export berhasil.");
            else JOptionPane.showMessageDialog(this, "Export gagal.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onImport() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Pilih file CSV untuk diimport");
        int r = fc.showOpenDialog(this);
        if (r == JFileChooser.APPROVE_OPTION) {
            File f = fc.getSelectedFile();
            int count = db.importFromCSV(f.getAbsolutePath());
            JOptionPane.showMessageDialog(this, "Import selesai. " + count + " baris ditambahkan.");
            loadTable(db.getAllContacts());
        }
    }

    public static void main(String[] args) {
        // optional: set system look and feel
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch(Exception e){}
        SwingUtilities.invokeLater(() -> {
            new ContactApp().setVisible(true);
        });
    }

    private static class Database {

        public Database() {
        }

        private List<Contact> getAllContacts() {
            throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
        }

        private int insertContact(Contact c) {
            throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
        }

        private boolean updateContact(Contact c) {
            throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
        }

        private boolean deleteContact(int selectedId) {
            throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
        }

        private List<Contact> searchContacts(String k) {
            throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
        }

        private boolean exportToCSV(String absolutePath) {
            throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
        }

        private int importFromCSV(String absolutePath) {
            throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
        }
    }
}
