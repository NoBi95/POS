package pos.model;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public class SupplierDAO {

    public static ObservableList<Supplier> getAllSuppliers(Connection conn) {
        ObservableList<Supplier> list = FXCollections.observableArrayList();

        if (conn == null) {
            System.err.println("SupplierDAO: Connection is null!");
            return list;
        }

        // Try with isActive first, fallback to basic query if it fails
        String sql = "SELECT id, name, email, phone, address, COALESCE(isActive, 1) as isActive FROM supplier ORDER BY name";

        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            
            while (rs.next()) {
                boolean isActive = true;
                try {
                    isActive = rs.getBoolean("isActive");
                } catch (Exception e) {
                    // Column doesn't exist in result, default to true
                    isActive = true;
                }
                
                // Handle null values from database
                String name = rs.getString("name");
                String email = rs.getString("email");
                String phone = rs.getString("phone");
                String address = rs.getString("address");
                
                // Ensure name is not null (required field)
                if (name == null) {
                    name = "";
                }
                
                list.add(new Supplier(
                        rs.getInt("id"),
                        name,
                        email != null ? email : "",
                        phone != null ? phone : "",
                        address != null ? address : "",
                        isActive
                ));
            }
            
            System.out.println("SupplierDAO: Loaded " + list.size() + " suppliers");
        } catch (Exception e) {
            // If query with isActive fails, try without it
            System.out.println("SupplierDAO: First query failed, trying without isActive column");
            try {
                String fallbackSql = "SELECT id, name, email, phone, address FROM supplier ORDER BY name";
                try (PreparedStatement ps = conn.prepareStatement(fallbackSql);
                     ResultSet rs = ps.executeQuery()) {
                    
                    while (rs.next()) {
                        // Handle null values from database
                        String name = rs.getString("name");
                        String email = rs.getString("email");
                        String phone = rs.getString("phone");
                        String address = rs.getString("address");
                        
                        // Ensure name is not null (required field)
                        if (name == null) {
                            name = "";
                        }
                        
                        list.add(new Supplier(
                                rs.getInt("id"),
                                name,
                                email != null ? email : "",
                                phone != null ? phone : "",
                                address != null ? address : "",
                                true // Default to active if column doesn't exist
                        ));
                    }
                    
                    System.out.println("SupplierDAO: Loaded " + list.size() + " suppliers (fallback query)");
                }
            } catch (Exception e2) {
                System.err.println("SupplierDAO: Error loading suppliers - " + e2.getMessage());
                e2.printStackTrace();
            }
        }

        return list;
    }
}
