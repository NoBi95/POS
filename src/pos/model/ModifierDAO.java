package pos.model;

import java.sql.*;
import javafx.collections.*;

public class ModifierDAO {

    public static ObservableList<ProductModifier> getByProduct(Connection conn, int productId){
        ObservableList<ProductModifier> list = FXCollections.observableArrayList();
        // Try with isActive first, fallback to basic query if it fails
        String sql = "SELECT id, productId, name, type, required, COALESCE(isActive, 1) as isActive FROM productmodifier WHERE productId=? ORDER BY id DESC";
        
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    boolean isActive = true;
                    try {
                        isActive = rs.getBoolean("isActive");
                    } catch (Exception e) {
                        isActive = true;
                    }
                    list.add(new ProductModifier(
                            rs.getInt("id"),
                            rs.getInt("productId"),
                            rs.getString("name"),
                            rs.getString("type"),
                            rs.getBoolean("required"),
                            isActive
                    ));
                }
            }
        } catch(Exception e) {
            // If query with isActive fails, try without it
            try {
                String fallbackSql = "SELECT id, productId, name, type, required FROM productmodifier WHERE productId=? ORDER BY id DESC";
                try (PreparedStatement ps = conn.prepareStatement(fallbackSql)) {
                    ps.setInt(1, productId);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            list.add(new ProductModifier(
                                    rs.getInt("id"),
                                    rs.getInt("productId"),
                                    rs.getString("name"),
                                    rs.getString("type"),
                                    rs.getBoolean("required"),
                                    true // Default to active
                            ));
                        }
                    }
                }
            } catch (Exception e2) {
                e2.printStackTrace();
            }
        }
        return list;
    }

    public static void insert(Connection conn, int productId, String name, String type, boolean required){
        // Try with isActive first, fallback to basic insert if it fails
        String sql = "INSERT INTO productmodifier(productId,name,type,required,isActive,createdAt,updatedAt) VALUES(?,?,?,?,1,NOW(),NOW())";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            ps.setString(2, name);
            ps.setString(3, type);
            ps.setBoolean(4, required);
            ps.executeUpdate();
        } catch(Exception e) {
            // If isActive column doesn't exist, insert without it
            if (e.getMessage().contains("isActive")) {
                try {
                    String fallbackSql = "INSERT INTO productmodifier(productId,name,type,required,createdAt,updatedAt) VALUES(?,?,?,?,NOW(),NOW())";
                    try (PreparedStatement ps = conn.prepareStatement(fallbackSql)) {
                        ps.setInt(1, productId);
                        ps.setString(2, name);
                        ps.setString(3, type);
                        ps.setBoolean(4, required);
                        ps.executeUpdate();
                    }
                } catch (Exception e2) {
                    e2.printStackTrace();
                }
            } else {
                e.printStackTrace();
            }
        }
    }

    public static void update(Connection conn, int id, String name, String type, boolean required){
        String sql = "UPDATE productmodifier SET name=?, type=?, required=?, updatedAt=NOW() WHERE id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, type);
            ps.setBoolean(3, required);
            ps.setInt(4, id);
            ps.executeUpdate();
        } catch(Exception e){ e.printStackTrace(); }
    }
    
    public static void updateStatus(Connection conn, int id, boolean isActive){
        // Check if isActive column exists, if not add it
        try (PreparedStatement checkCol = conn.prepareStatement(
            "SELECT COUNT(*) as count FROM information_schema.COLUMNS " +
            "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'productmodifier' AND COLUMN_NAME = 'isActive'")) {
            ResultSet rs = checkCol.executeQuery();
            if (rs.next() && rs.getInt("count") == 0) {
                // Add isActive column if it doesn't exist
                try (PreparedStatement alterTable = conn.prepareStatement(
                    "ALTER TABLE productmodifier ADD COLUMN isActive BOOLEAN DEFAULT TRUE")) {
                    alterTable.executeUpdate();
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        // Update isActive status
        try (PreparedStatement ps = conn.prepareStatement(
            "UPDATE productmodifier SET isActive = ?, updatedAt = NOW() WHERE id = ?")) {
            ps.setBoolean(1, isActive);
            ps.setInt(2, id);
            ps.executeUpdate();
        } catch(Exception e){ e.printStackTrace(); }
    }

    public static void delete(Connection conn, int id){
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM productmodifier WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch(Exception e){ e.printStackTrace(); }
    }
}
