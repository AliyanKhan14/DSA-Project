import java.util.LinkedList;

public class Menu {
    private final LinkedList<FoodItem> items = new LinkedList<>();

    public void addItem(FoodItem item) {
        items.add(item);
    }

    
    public FoodItem getItem(int number) {
        if (number < 1 || number > items.size()) return null;
        return items.get(number - 1);
    }

    public boolean removeItem(int number) {
        if (number < 1 || number > items.size()) return false;
        items.remove(number - 1);
        return true;
    }

    public LinkedList<FoodItem> getItems() {
        return items;
    }
}