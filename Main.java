
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        CanteenManager manager = new CanteenManager();
        QueueManager queueManager = new QueueManager();

        manager.addFood(new FoodItem(101, "Burger", 350));
        manager.addFood(new FoodItem(102, "Fries", 150));
        manager.addFood(new FoodItem(103, "Sandwich", 200));
        manager.addFood(new FoodItem(104, "Pizza", 500));
        manager.addFood(new FoodItem(105, "Cold Drink", 100));

        System.out.println("===== CANTEEN MENU =====");

        for (int i = 0; i < manager.menu.size(); i++) {
            System.out.println((i + 1) + ". "
                    + manager.menu.get(i).getFoodName()
                    + " - Rs. "
                    + manager.menu.get(i).getPrice());
        }

        Order order = new Order(1, 5);

        String again;

        do {
            System.out.print("\nEnter food name: ");
            String name = sc.next();

            boolean found = false;

            for (int i = 0; i < manager.menu.size(); i++) {

                if (manager.menu.get(i).getFoodName().equalsIgnoreCase(name)) {

                    System.out.print("Enter quantity: ");
                    int quantity = sc.nextInt();

                    order.addItem(manager.menu.get(i), quantity);

                    found = true;
                    break;
                }
            }

            if (!found) {
                System.out.println("Wrong item!");
                sc.close();
                return;
            }

            System.out.print("Add another item? (yes/no): ");
            again = sc.next();

        } while (again.equalsIgnoreCase("yes"));

        manager.addOrder(order);
        queueManager.addOrder(order);

        System.out.println("\n===== CUSTOMER SECTION =====");
        System.out.println("Your Order:");
        order.displayOrder();

        System.out.println("\n===== OWNER SECTION =====");
        System.out.println("New Order Received:");
        queueManager.displayOrders();

        System.out.println("\n===== PROCESSING ORDER =====");
        queueManager.processOrder();

        sc.close();
    }
}
