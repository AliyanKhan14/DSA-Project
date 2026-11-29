
import java.util.Queue;
import java.util.LinkedList;

public class QueueManager {

    private Queue<Order> orderQueue;

    public QueueManager() {
        orderQueue = new LinkedList<>();
    }

    public void addOrder(Order order) {
        orderQueue.add(order);
        System.out.println("Order added to queue successfully!");
    }

    public void processOrder() {

        if (orderQueue.isEmpty()) {
            System.out.println("No orders available!");
            return;
        }

        Order order = orderQueue.poll();

        System.out.println("Processing Order:");
        System.out.println("Order ID: " + order.getOrderId());
        System.out.println("Order processed successfully!");
    }

    public void displayOrders() {

        if (orderQueue.isEmpty()) {
            System.out.println("No pending orders!");
            return;
        }

        System.out.println("Pending Orders:");

        for (Order order : orderQueue) {
            System.out.println("Order ID: " + order.getOrderId());
        }
    }

    public boolean isEmpty() {
        return orderQueue.isEmpty();
    }
}
