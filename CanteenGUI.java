import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import javax.swing.*;

public class CanteenGUI extends JFrame {

    // ek placed order aur us ka status
    private static class Ticket {
        int id;
        Customer customer;
        String items;
        double total;
        String status = "PENDING";

        @Override
        public String toString() {
            return "#" + id + " | " + customer + " | " + items + " | Rs. " + total + " | " + status;
        }
    }

    private final CanteenManager manager = new CanteenManager();
    private final QueueManager queueManager = new QueueManager();
    private final Menu menu = new Menu();
    private final Inventory inventory = new Inventory();
    private UndoManager undoManager = new UndoManager();

    private final ArrayList<FoodItem> cartItems = new ArrayList<>();
    private final ArrayList<Integer> cartQty = new ArrayList<>();
    private final DefaultListModel<String> cartModel = new DefaultListModel<>();
    private final DefaultListModel<Ticket> ticketModel = new DefaultListModel<>();
    private int nextId = 1;

    private final JTextField nameField = new JTextField();
    private final JTextField rollField = new JTextField();
    private final DefaultListModel<String> menuModel = new DefaultListModel<>();
    private final JList<String> menuList = new JList<>(menuModel);
    private final JSpinner qtySpinner = new JSpinner(new SpinnerNumberModel(1, 1, 20, 1));
    private final JList<Ticket> studentOrders = new JList<>(ticketModel);
    private final JLabel totalLabel = new JLabel("Total: Rs. 0.0");

    public CanteenGUI() {
        super("Canteen Management System");
        loadMenu();

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Student", studentPanel());
        tabs.addTab("Canteen Owner", ownerPanel());
        add(tabs);

        setSize(750, 550);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
    }

    private void loadMenu() {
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
            menuModel.addElement(food.getFoodName() + " - Rs. " + food.getPrice());
        }
    }

    private JPanel studentPanel() {
        JPanel details = new JPanel(new GridLayout(2, 2, 5, 5));
        details.add(new JLabel("Name:"));
        details.add(nameField);
        details.add(new JLabel("Roll No:"));
        details.add(rollField);

        JPanel lists = new JPanel(new GridLayout(1, 2, 10, 0));
        lists.add(titled(menuList, "Menu"));
        lists.add(titled(new JList<>(cartModel), "Cart"));

        JPanel buttons = new JPanel();
        buttons.add(new JLabel("Qty:"));
        buttons.add(qtySpinner);
        buttons.add(button("Add", this::addToCart));
        buttons.add(button("Undo", this::undo));
        buttons.add(button("Place Order", this::placeOrder));
        buttons.add(totalLabel);

        JPanel middle = new JPanel(new BorderLayout());
        middle.add(lists);
        middle.add(buttons, BorderLayout.SOUTH);

        JPanel status = new JPanel(new BorderLayout());
        status.add(titled(studentOrders, "Order Status"));
        status.add(button("Pay Selected Order", this::pay), BorderLayout.SOUTH);

        JPanel center = new JPanel(new GridLayout(2, 1));
        center.add(middle);
        center.add(status);

        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.add(details, BorderLayout.NORTH);
        panel.add(center);
        return panel;
    }

    private JPanel ownerPanel() {
        JPanel buttons = new JPanel();
        buttons.add(button("Accept Next Order", this::acceptNext));
        buttons.add(button("Mark Next Ready", this::readyNext));

        JPanel panel = new JPanel(new BorderLayout());
        panel.add(titled(new JList<>(ticketModel), "Orders (first come, first served)"));
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private JScrollPane titled(JComponent component, String title) {
        JScrollPane pane = new JScrollPane(component);
        pane.setBorder(BorderFactory.createTitledBorder(title));
        return pane;
    }

    private JButton button(String text, Runnable action) {
        JButton b = new JButton(text);
        b.addActionListener(e -> action.run());
        return b;
    }

    private void message(String text) {
        JOptionPane.showMessageDialog(this, text);
    }

    private void addToCart() {
        int index = menuList.getSelectedIndex();
        if (index < 0) {
            message("Select an item from the menu.");
            return;
        }
        FoodItem food = menu.getItem(index + 1);
        int qty = (Integer) qtySpinner.getValue();
        String foodName = food.getFoodName();

        if (!inventory.reduceStock(foodName, qty)) {
            message("Only " + inventory.getStock(foodName) + " left.");
            return;
        }
        cartItems.add(food);
        cartQty.add(qty);
        cartModel.addElement(foodName + " x " + qty);

        undoManager.record(() -> {
            int last = cartItems.size() - 1;
            cartItems.remove(last);
            cartQty.remove(last);
            cartModel.remove(last);
            inventory.addStock(foodName, qty);
        });
        updateTotal();
    }

    private void undo() {
        if (!undoManager.undo()) message("Nothing to undo.");
        updateTotal();
    }

    private double cartTotal() {
        double total = 0;
        for (int i = 0; i < cartItems.size(); i++) {
            total += cartItems.get(i).getPrice() * cartQty.get(i);
        }
        return total;
    }

    private void updateTotal() {
        totalLabel.setText("Total: Rs. " + cartTotal());
    }

    private void placeOrder() {
        String name = nameField.getText().trim();
        String roll = rollField.getText().trim();
        if (name.isEmpty() || roll.isEmpty() || cartItems.isEmpty()) {
            message("Enter name, roll number and add at least one item.");
            return;
        }

        Order order = new Order(nextId, 5);
        for (int i = 0; i < cartItems.size(); i++) {
            order.addItem(cartItems.get(i), cartQty.get(i));
        }
        manager.addOrder(order);
        queueManager.addOrder(order);

        Ticket ticket = new Ticket();
        ticket.id = nextId++;
        ticket.customer = new Customer(name, roll);
        ticket.items = String.join(", ", java.util.Collections.list(cartModel.elements()));
        ticket.total = cartTotal();
        ticketModel.addElement(ticket);

        cartItems.clear();
        cartQty.clear();
        cartModel.clear();
        undoManager = new UndoManager(); // placed order undo nahi hoga
        updateTotal();
        message("Order #" + ticket.id + " sent to canteen.");
    }

    // sab se purana order jis ka status 'from' hai
    private Ticket moveNext(String from, String to) {
        for (int i = 0; i < ticketModel.size(); i++) {
            Ticket t = ticketModel.get(i);
            if (t.status.equals(from)) {
                t.status = to;
                ticketModel.set(i, t); // list refresh
                return t;
            }
        }
        return null;
    }

    private void acceptNext() {
        Ticket t = moveNext("PENDING", "ACCEPTED");
        message(t == null ? "No pending order." : "Order #" + t.id + " accepted!");
    }

    private void readyNext() {
        Ticket t = moveNext("ACCEPTED", "READY");
        if (t == null) {
            message("No accepted order.");
            return;
        }
        queueManager.processOrder(); // queue se sab se purana order nikalta hai
        message("Order #" + t.id + " is ready. Please come and collect it.");
    }

    private void pay() {
        Ticket t = studentOrders.getSelectedValue();
        if (t == null || !t.status.equals("READY")) {
            message("Select an order that is READY.");
            return;
        }
        String[] methods = {"Cash", "Online"};
        int choice = JOptionPane.showOptionDialog(this, "Total: Rs. " + t.total, "Payment",
                JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, methods, methods[0]);
        if (choice < 0) return;
        t.status = "PAID (" + methods[choice] + ")";
        ticketModel.set(ticketModel.indexOf(t), t);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new CanteenGUI().setVisible(true));
    }
}