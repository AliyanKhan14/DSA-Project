import java.util.HashMap;

public class Inventory {
    private final HashMap<String, Integer> stock = new HashMap<>();

    public void addStock(String item, int qty) {
        if (qty > 0) stock.put(item, getStock(item) + qty);
    }

    public int getStock(String item) {
        return stock.getOrDefault(item, 0);
    }

    
    public boolean reduceStock(String item, int qty) {
        if (qty <= 0 || getStock(item) < qty) return false;
        stock.put(item, getStock(item) - qty);
        return true;
    }
}