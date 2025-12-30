package pos.model;

public class Supplier {
    private final int id;
    private final String name;
    private final String email;
    private final String phone;
    private final String address;
    private final boolean isActive;

    public Supplier(int id, String name, String email, String phone, String address, boolean isActive) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.address = address;
        this.isActive = isActive;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getAddress() { return address; }
    public boolean getIsActive() { return isActive; }

    @Override
    public String toString() {
        return name; // ComboBox display
    }
}
