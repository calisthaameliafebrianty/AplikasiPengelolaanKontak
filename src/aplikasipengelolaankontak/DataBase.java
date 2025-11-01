package aplikasipengelolaankontak;

import java.sql.*;
import java.util.*;
import java.io.*;


public class DataBase{
    private static final String DB_URL = "jdbc:sqlite:contacts.db";

    public DataBase() {
        createTableIfNotExists();
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(DB_URL);
    }

    private void createTableIfNotExists() {
        String sql = "CREATE TABLE IF NOT EXISTS contacts ("
                   + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                   + "name TEXT NOT NULL,"
                   + "phone TEXT NOT NULL,"
                   + "category TEXT,"
                   + "notes TEXT"
                   + ");";
        try (Connection conn = connect(); Statement st = conn.createStatement()) {
            st.execute(sql);
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }

    public List<Contact> getAllContacts() {
        List<Contact> list = new ArrayList<>();
        String sql = "SELECT * FROM contacts ORDER BY name COLLATE NOCASE";
        try (Connection conn = connect(); Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new Contact(
                    rs.getInt("id"),
                    rs.getString("name"),
                    rs.getString("phone"),
                    rs.getString("category"),
                    rs.getString("notes")
                ));
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return list;
    }

    public List<Contact> searchContacts(String keyword) {
        List<Contact> list = new ArrayList<>();
        String sql = "SELECT * FROM contacts WHERE name LIKE ? OR phone LIKE ? ORDER BY name COLLATE NOCASE";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            String k = "%" + keyword + "%";
            ps.setString(1, k);
            ps.setString(2, k);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new Contact(
                    rs.getInt("id"),
                    rs.getString("name"),
                    rs.getString("phone"),
                    rs.getString("category"),
                    rs.getString("notes")
                ));
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return list;
    }

    public int insertContact(Contact c) {
        String sql = "INSERT INTO contacts(name,phone,category,notes) VALUES(?,?,?,?)";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, c.getName());
            ps.setString(2, c.getPhone());
            ps.setString(3, c.getCategory());
            ps.setString(4, c.getNotes());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) return keys.getInt(1);
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return -1;
    }

    public boolean updateContact(Contact c) {
        String sql = "UPDATE contacts SET name=?, phone=?, category=?, notes=? WHERE id=?";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, c.getName());
            ps.setString(2, c.getPhone());
            ps.setString(3, c.getCategory());
            ps.setString(4, c.getNotes());
            ps.setInt(5, c.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return false;
    }

    public boolean deleteContact(int id) {
        String sql = "DELETE FROM contacts WHERE id=?";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return false;
    }

    // CSV export
    public boolean exportToCSV(String filepath) {
        List<Contact> all = getAllContacts();
        try (PrintWriter pw = new PrintWriter(new FileWriter(filepath))) {
            pw.println("id,name,phone,category,notes");
            for (Contact c : all) {
                pw.printf("%d,%s,%s,%s,%s%n",
                          c.getId(),
                          escapeCsv(c.getName()),
                          escapeCsv(c.getPhone()),
                          escapeCsv(c.getCategory()),
                          escapeCsv(c.getNotes()));
            }
            return true;
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }

    private String escapeCsv(String s) {
        if (s == null) return "";
        String out = s.replace("\"", "\"\"");
        if (out.contains(",") || out.contains("\"") || out.contains("\n")) {
            out = "\"" + out + "\"";
        }
        return out;
    }

    // CSV import (append)
    public int importFromCSV(String filepath) {
        int count = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(filepath))) {
            String line = br.readLine(); // skip header (if present)
            if (line == null) return 0;
            // If first line not header and contains digits in first token, treat as data; else skip header
            if (!line.toLowerCase().startsWith("id,") && !line.toLowerCase().startsWith("name,")) {
                // treat as data - process it
                processCsvLine(line);
                count++;
            }
            while ((line = br.readLine()) != null) {
                if (processCsvLine(line)) count++;
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return count;
    }

    private boolean processCsvLine(String line) {
        // Very simple CSV parsing for our export format (not fully general)
        List<String> parts = parseCsvLine(line);
        if (parts.size() >= 4) {
            String name = parts.get(1);
            String phone = parts.get(2);
            String category = parts.get(3);
            String notes = parts.size() > 4 ? parts.get(4) : "";
            insertContact(new Contact(name, phone, category, notes));
            return true;
        }
        return false;
    }

    private List<String> parseCsvLine(String line) {
        List<String> res = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        for (int i=0;i<line.length();i++) {
            char ch = line.charAt(i);
            if (ch == '"' ) {
                if (inQuotes && i+1 < line.length() && line.charAt(i+1) == '"') {
                    cur.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (ch == ',' && !inQuotes) {
                res.add(cur.toString());
                cur.setLength(0);
            } else {
                cur.append(ch);
            }
        }
        res.add(cur.toString());
        return res;
    }
}