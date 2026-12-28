public class Customer {
    private final String name;
    private final String rollNo;

    public Customer(String name, String rollNo) {
        this.name = name;
        this.rollNo = rollNo;
    }

    public String getName() { return name; }
    public String getRollNo() { return rollNo; }

    public String toString() {
        return name + " (" + rollNo + ")";
    }
}