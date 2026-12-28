
import java.util.ArrayList;
import java.util.Scanner;
 
public class Main {
    public static void main(String[] args) {
 
        Scanner sc = new Scanner(System.in);
 
        CanteenManager manager = new CanteenManager();
        QueueManager queueManager = new QueueManager();
        Menu menu = new Menu();
        Inventory inventory = new Inventory();
        UndoManager undoManager = new UndoManager();
 
        FoodItem[] foods = {
            new FoodItem(101, "Burger", 350),
            new FoodItem(102, "Fries", 150),
            new FoodItem(103, "Sandwich", 200),
            new FoodItem(104, "Pizza", 500),
            new FoodItem(105, "Cold Drink", 100)
        };
 
        for (FoodItem food : foods) {
            manager.addFood(food);
            menu.addItem(food);
            inventory.addStock(food.getFoodName(), 20);
        }
 
        System.out.print("Enter your name: ");
        String customerName = sc.nextLine().trim();
        System.out.print("Enter your roll number: ");
        Customer customer = new Customer(customerName, sc.nextLine().trim());
 
        System.out.println("\n===== CANTEEN MENU =====");
        for (int i = 1; i <= menu.getItems().size(); i++) {
            FoodItem food = menu.getItem(i);
            System.out.println(i + ". " + food.getFoodName() + " - Rs. " + food.getPrice());
        }
 
        // cart: order confirm hone tak items yahan rahenge, taake undo ho sake
        ArrayList<FoodItem> cartItems = new ArrayList<>();
        ArrayList<Integer> cartQty = new ArrayList<>();
 
        while (true) {
            System.out.print("\nEnter food name (or 'undo' / 'done'): ");
            String name = sc.nextLine().trim();
 
            if (name.equalsIgnoreCase("done")) break;
 
            if (name.equalsIgnoreCase("undo")) {
                System.out.println(undoManager.undo() ? "Last item removed." : "Nothing to undo.");
                continue;
            }
 
            FoodItem selected = null;
            for (FoodItem food : menu.getItems()) {
                if (food.getFoodName().equalsIgnoreCase(name)) {
                    selected = food;
                    break;
                }
            }
 
            if (selected == null) {
                System.out.println("Write item name!");
                continue; // dobara poochega
            }
 
            System.out.print("Enter quantity: ");
            int quantity;
            try {
                quantity = Integer.parseInt(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a number.");
                continue;
            }
 
            String foodName = selected.getFoodName();
            if (!inventory.reduceStock(foodName, quantity)) {
                System.out.println("Invalid quantity. Available: " + inventory.getStock(foodName));
                continue;
            }
 
            cartItems.add(selected);
            cartQty.add(quantity);
 
            int addedQty = quantity;
            undoManager.record(() -> {
                cartItems.remove(cartItems.size() - 1);
                cartQty.remove(cartQty.size() - 1);
                inventory.addStock(foodName, addedQty);
            });
            System.out.println("Added to cart.");
        }
 
        if (cartItems.isEmpty()) {
            System.out.println("No items ordered.");
            sc.close();
            return;
        }
 
        Order order = new Order(1, 5);
        double total = 0;
        for (int i = 0; i < cartItems.size(); i++) {
            order.addItem(cartItems.get(i), cartQty.get(i));
            total += cartItems.get(i).getPrice() * cartQty.get(i);
        }
 
        manager.addOrder(order);
        queueManager.addOrder(order);
 
        System.out.println("\n===== CUSTOMER SECTION =====");
        System.out.println("Customer: " + customer);
        System.out.println("Your Order:");
        order.displayOrder();
        System.out.println("Total Bill: Rs. " + total);
 
        System.out.println("\n===== OWNER SECTION =====");
        System.out.println("New Order Received:");
        queueManager.displayOrders();
 
        System.out.println("\n===== PROCESSING ORDER =====");
        queueManager.processOrder();
 
        sc.close();
    }
}