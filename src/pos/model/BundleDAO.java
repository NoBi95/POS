package pos.model;

import java.sql.*;
import javafx.collections.*;

public class BundleDAO {

    public static ObservableList<BundleItem> getItems(Connection conn, int bundleProductId){
        ObservableList<BundleItem> list = FXCollections.observableArrayList();
        String sql =
            "SELECT b.id, b.bundleProductId, b.itemProductId, p.name AS itemName, b.quantity " +
            "FROM productbundle b JOIN product p ON p.id=b.itemProductId " +
            "WHERE b.bundleProductId=? ORDER BY b.id DESC";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bundleProductId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new BundleItem(
                            rs.getInt("id"),
                            rs.getInt("bundleProductId"),
                            rs.getInt("itemProductId"),
                            rs.getString("itemName"),
                            rs.getInt("quantity")
                    ));
                }
            }
        } catch(Exception e){ e.printStackTrace(); }
        return list;
    }

    public static void insert(Connection conn, int bundleProductId, int itemProductId, int qty) throws SQLException {
        // Check if the item already exists in this bundle (enforce unique constraint)
        String checkSql = "SELECT COUNT(*) as count FROM productbundle WHERE bundleProductId=? AND itemProductId=?";
        try (PreparedStatement checkPs = conn.prepareStatement(checkSql)) {
            checkPs.setInt(1, bundleProductId);
            checkPs.setInt(2, itemProductId);
            try (ResultSet rs = checkPs.executeQuery()) {
                if (rs.next() && rs.getInt("count") > 0) {
                    throw new SQLException("This product is already in the bundle. Use Update to change the quantity.");
                }
            }
        }
        
        String sql = "INSERT INTO productbundle(bundleProductId,itemProductId,quantity,createdAt,updatedAt) VALUES(?,?,?,NOW(),NOW())";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bundleProductId);
            ps.setInt(2, itemProductId);
            ps.setInt(3, qty);
            ps.executeUpdate();
        }
    }
    
    public static boolean itemExists(Connection conn, int bundleProductId, int itemProductId) {
        String sql = "SELECT COUNT(*) as count FROM productbundle WHERE bundleProductId=? AND itemProductId=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bundleProductId);
            ps.setInt(2, itemProductId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("count") > 0;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    public static void update(Connection conn, int id, int qty){
        String sql = "UPDATE productbundle SET quantity=?, updatedAt=NOW() WHERE id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, qty);
            ps.setInt(2, id);
            ps.executeUpdate();
        } catch(Exception e){ e.printStackTrace(); }
    }

    public static void delete(Connection conn, int id){
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM productbundle WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch(Exception e){ e.printStackTrace(); }
    }
}
