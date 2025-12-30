package pos.model;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import session.Category;

public class CategoryDAO {

    public static ObservableList<Category> getAllCategories(Connection conn) {
        ObservableList<Category> categories = FXCollections.observableArrayList();
        
        // Try to get isActive column, if it doesn't exist, default to true
        try {
            // First try with isActive column
            try (PreparedStatement stmt = conn.prepareStatement("SELECT id, name, isActive FROM category");
                 ResultSet rs = stmt.executeQuery()) {
                
                while (rs.next()) {
                    int id = rs.getInt("id");
                    String name = rs.getString("name");
                    boolean isActive = true;
                    try {
                        isActive = rs.getBoolean("isActive");
                    } catch (SQLException e) {
                        isActive = true;
                    }
                    categories.add(new Category(id, name, isActive));
                }
            }
        } catch (SQLException e) {
            // If isActive column doesn't exist, try without it
            if (e.getMessage().contains("isActive") || e.getMessage().contains("Unknown column")) {
                try (PreparedStatement stmt = conn.prepareStatement("SELECT id, name FROM category");
                     ResultSet rs = stmt.executeQuery()) {
                    
                    while (rs.next()) {
                        int id = rs.getInt("id");
                        String name = rs.getString("name");
                        categories.add(new Category(id, name, true)); // Default to active
                    }
                } catch (SQLException e2) {
                    e2.printStackTrace();
                }
            } else {
                e.printStackTrace();
            }
        }

        return categories;
    }
    
    public static void insertCategory(Connection conn, String name) {
        try (PreparedStatement ps =
             conn.prepareStatement("INSERT INTO category (name) VALUES (?)")) {
            ps.setString(1, name);
            ps.executeUpdate();
        } catch (Exception e) { e.printStackTrace(); }
    }

    public static void updateCategory(Connection conn, int id, String name) {
        try (PreparedStatement ps =
             conn.prepareStatement("UPDATE category SET name=? WHERE id=?")) {
            ps.setString(1, name);
            ps.setInt(2, id);
            ps.executeUpdate();
        } catch (Exception e) { e.printStackTrace(); }
    }

    public static void deleteCategory(Connection conn, int id) {
        try (PreparedStatement ps =
             conn.prepareStatement("DELETE FROM category WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (Exception e) { e.printStackTrace(); }
    }

}
