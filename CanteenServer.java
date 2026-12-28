import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CanteenServer {

    // har student ki apni cart aur apna undo stack
    static class Cart {
        List<FoodItem> items = new ArrayList<>();
        List<Integer> qty = new ArrayList<>();
        UndoManager undo = new UndoManager();
    }

    static class Ticket {
        int id;
        String clientId;
        Customer customer;
        String items;
        double total;
        String status = "PENDING";
    }

    static final CanteenManager manager = new CanteenManager();
    static final QueueManager queueManager = new QueueManager();
    static final Menu menu = new Menu();
    static final Inventory inventory = new Inventory();
    static final Map<String, Cart> carts = new HashMap<>();
    static final List<Ticket> tickets = new ArrayList<>();

    public static void main(String[] args) throws IOException {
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

        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/", CanteenServer::handle);
        server.start();
        System.out.println("Student: http://localhost:8080");
        System.out.println("Owner:   http://localhost:8080/owner");
    }

    static void handle(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if (path.equals("/")) {
            send(ex, "text/html", STUDENT);
            return;
        }
        if (path.equals("/owner")) {
            send(ex, "text/html", OWNER);
            return;
        }

        Map<String, String> p = new HashMap<>();
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        for (String pair : body.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2) p.put(kv[0], URLDecoder.decode(kv[1], StandardCharsets.UTF_8));
        }

        String clientId = p.getOrDefault("client", "");
        Cart cart = carts.computeIfAbsent(clientId, k -> new Cart());
        String message = "";

        switch (path) {
            case "/api/add" -> message = add(cart, p);
            case "/api/undo" -> message = cart.undo.undo() ? "Last item removed" : "Nothing to undo";
            case "/api/order" -> message = placeOrder(clientId, cart, p);
            case "/api/accept" -> message = move("PENDING", "ACCEPTED");
            case "/api/ready" -> {
                message = move("ACCEPTED", "READY");
                if (message.startsWith("Order")) queueManager.processOrder();
            }
            case "/api/pay" -> {
                for (Ticket t : tickets) {
                    if (String.valueOf(t.id).equals(p.get("id")) && t.clientId.equals(clientId)
                            && t.status.equals("READY")) {
                        t.status = "PAID (" + ("Online".equals(p.get("method")) ? "Online" : "Cash") + ")";
                        message = "Payment done";
                    }
                }
            }
            default -> { }
        }
        send(ex, "application/json", state(clientId, message));
    }

    static String add(Cart cart, Map<String, String> p) {
        int number;
        int qty;
        try {
            number = Integer.parseInt(p.get("item"));
            qty = Integer.parseInt(p.get("qty"));
        } catch (NumberFormatException e) {
            return "Enter a valid quantity";
        }
        FoodItem food = menu.getItem(number);
        if (food == null) return "Item not found";
        String name = food.getFoodName();
        if (!inventory.reduceStock(name, qty)) return "Available: " + inventory.getStock(name);

        cart.items.add(food);
        cart.qty.add(qty);
        cart.undo.record(() -> {
            cart.items.remove(cart.items.size() - 1);
            cart.qty.remove(cart.qty.size() - 1);
            inventory.addStock(name, qty);
        });
        return name + " added";
    }

    static String placeOrder(String clientId, Cart cart, Map<String, String> p) {
        String name = p.getOrDefault("name", "").trim();
        String roll = p.getOrDefault("roll", "").trim();
        if (name.isEmpty() || roll.isEmpty() || cart.items.isEmpty()) {
            return "Enter name, roll number and add an item";
        }

        Ticket t = new Ticket();
        t.id = tickets.size() + 1;
        Order order = new Order(t.id, 5);
        for (int i = 0; i < cart.items.size(); i++) {
            order.addItem(cart.items.get(i), cart.qty.get(i));
        }
        manager.addOrder(order);
        queueManager.addOrder(order);

        t.clientId = clientId;
        t.customer = new Customer(name, roll);
        t.items = cartText(cart);
        t.total = total(cart);
        tickets.add(t);
        carts.remove(clientId); // placed order undo nahi hoga
        return "Order #" + t.id + " sent to canteen";
    }

    // sab se purana order pehle (FIFO)
    static String move(String from, String to) {
        for (Ticket t : tickets) {
            if (t.status.equals(from)) {
                t.status = to;
                return "Order #" + t.id + " " + to.toLowerCase();
            }
        }
        return "No " + from.toLowerCase() + " order";
    }

    static String cartText(Cart cart) {
        List<String> parts = new ArrayList<>();
        for (int i = 0; i < cart.items.size(); i++) {
            parts.add(cart.items.get(i).getFoodName() + " x " + cart.qty.get(i));
        }
        return String.join(", ", parts);
    }

    static double total(Cart cart) {
        double sum = 0;
        for (int i = 0; i < cart.items.size(); i++) {
            sum += cart.items.get(i).getPrice() * cart.qty.get(i);
        }
        return sum;
    }

    static String quote(String s) {
        StringBuilder out = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            if (c == '"' || c == '\\') out.append('\\').append(c);
            else if (c >= ' ') out.append(c);
        }
        return out.append('"').toString();
    }

    // owner (client khali) ko sab orders, student ko sirf apne
    static String state(String clientId, String message) {
        List<String> foods = new ArrayList<>();
        for (FoodItem f : menu.getItems()) {
            foods.add("{\"name\":" + quote(f.getFoodName()) + ",\"price\":" + f.getPrice() + "}");
        }
        List<String> orders = new ArrayList<>();
        for (Ticket t : tickets) {
            if (clientId.isEmpty() || t.clientId.equals(clientId)) {
                orders.add("{\"id\":" + t.id + ",\"who\":" + quote(t.customer.toString())
                        + ",\"items\":" + quote(t.items) + ",\"total\":" + t.total
                        + ",\"status\":" + quote(t.status) + "}");
            }
        }
        Cart cart = carts.getOrDefault(clientId, new Cart());
        return "{\"message\":" + quote(message) + ",\"menu\":[" + String.join(",", foods)
                + "],\"cart\":" + quote(cartText(cart)) + ",\"total\":" + total(cart)
                + ",\"orders\":[" + String.join(",", orders) + "]}";
    }

    static void send(HttpExchange ex, String type, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", type + "; charset=utf-8");
        ex.sendResponseHeaders(200, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.close();
    }

    static final String STYLE = """
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <style>
          body{font-family:Arial,sans-serif;max-width:520px;margin:auto;padding:16px;background:#fff8f0;color:#222}
          .card{background:#fff;border:1px solid #eadbc8;border-radius:10px;padding:12px;margin:10px 0}
          input,select{padding:9px;margin:4px 0;font-size:16px}
          button{background:#d9480f;color:#fff;border:0;border-radius:8px;padding:10px 14px;margin:4px;font-size:15px}
        </style>
        """;

    static final String STUDENT = "<!DOCTYPE html>" + STYLE + """
        <title>Canteen</title>
        <h2>Canteen Order</h2>
        <div class="card"><input id="name" placeholder="Name"> <input id="roll" placeholder="Roll No"></div>
        <div class="card">
          <select id="item"></select> <input id="qty" type="number" value="1" min="1" max="20">
          <div><button onclick="add()">Add</button><button onclick="call('undo')">Undo</button></div>
          <p id="cart"></p>
          <button onclick="order()">Place Order</button>
        </div>
        <p id="msg"></p>
        <h3>My Orders</h3>
        <div id="orders"></div>
        <script>
          const $ = id => document.getElementById(id);
          let client = localStorage.getItem('client');
          if (!client) { client = 'c' + Date.now() + Math.random(); localStorage.setItem('client', client); }

          async function call(action, data = {}) {
            const res = await fetch('/api/' + action, {method: 'POST', body: new URLSearchParams({client, ...data})});
            const s = await res.json();
            if (s.message) $('msg').textContent = s.message;
            if (!$('item').options.length)
              s.menu.forEach((f, i) => $('item').add(new Option(f.name + ' - Rs. ' + f.price, i + 1)));
            $('cart').textContent = 'Cart: ' + (s.cart || 'empty') + ' | Total: Rs. ' + s.total;
            $('orders').replaceChildren(...s.orders.map(card));
          }

          function card(o) {
            const d = document.createElement('div');
            d.className = 'card';
            const text = {PENDING: 'Waiting for canteen', ACCEPTED: 'Order accepted',
                          READY: 'Order ready, please collect it'}[o.status] || o.status;
            d.textContent = '#' + o.id + ' ' + o.items + ' | Rs. ' + o.total + ' | ' + text;
            if (o.status === 'READY') ['Cash', 'Online'].forEach(m => {
              const b = document.createElement('button');
              b.textContent = 'Pay ' + m;
              b.onclick = () => call('pay', {id: o.id, method: m});
              d.append(b);
            });
            return d;
          }

          const add = () => call('add', {item: $('item').value, qty: $('qty').value});
          const order = () => call('order', {name: $('name').value, roll: $('roll').value});
          call('state');
          setInterval(() => call('state'), 3000);
        </script>
        """;

    static final String OWNER = "<!DOCTYPE html>" + STYLE + """
        <title>Canteen Owner</title>
        <h2>Canteen Owner</h2>
        <button onclick="call('accept')">Accept Next</button>
        <button onclick="call('ready')">Mark Next Ready</button>
        <p id="msg"></p>
        <div id="orders"></div>
        <h3>Scan to order</h3>
        <div id="qr"></div>
        <script src="https://cdnjs.cloudflare.com/ajax/libs/qrcodejs/1.0.0/qrcode.min.js"></script>
        <script>
          const $ = id => document.getElementById(id);
          async function call(action) {
            const res = await fetch('/api/' + action, {method: 'POST'});
            const s = await res.json();
            if (s.message) $('msg').textContent = s.message;
            $('orders').replaceChildren(...s.orders.map(o => {
              const d = document.createElement('div');
              d.className = 'card';
              d.textContent = '#' + o.id + ' | ' + o.who + ' | ' + o.items + ' | Rs. ' + o.total + ' | ' + o.status;
              return d;
            }));
          }
          call('state');
          setInterval(() => call('state'), 3000);
          if (window.QRCode) new QRCode($('qr'), location.origin + '/');
        </script>
        """;
}