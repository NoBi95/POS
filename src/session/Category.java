
package session;

public class Category {
    private int id;
    private String category;
    private boolean isActive;

    public Category(int id, String category) {
        this.category = category;
        this.id = id;
        this.isActive = true; // Default to active
    }
    
    public Category(int id, String category, boolean isActive) {
        this.category = category;
        this.id = id;
        this.isActive = isActive;
    }

    public String getCategory() {
        return category; 
    }
    
    public int getId() {
        return id;
    }
    
    public boolean getIsActive() {
        return isActive;
    }
    
    @Override
    public String toString() {
        return category;
    }
}
