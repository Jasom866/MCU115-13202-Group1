package tw.edu.hw8.usedcar;

public final class CarCheck {
    public static void main(String[] args) {
        Car car = Car.parse(" Toyota ", " Corolla ", " 2020 ", "520,000");
        if (!"Toyota".equals(car.brand) || !"Corolla".equals(car.model)
                || car.year != 2020 || car.price != 520000) throw new AssertionError("Valid input");
        bad(" ", "Corolla", "2020", "520000", "brand");
        bad("Toyota", "", "2020", "520000", "model");
        bad("Toyota", "Corolla", "20a0", "520000", "year");
        bad("Toyota", "Corolla", "1885", "520000", "year");
        bad("Toyota", "Corolla", "9999", "520000", "year");
        bad("Toyota", "Corolla", "2020", "0", "price");
        bad("Toyota", "Corolla", "2020", "-123", "price");
        bad("Toyota", "Corolla", "2020", "123.5", "price");
        System.out.println("9 Car validation checks passed.");
    }
    private static void bad(String a, String b, String c, String d, String field) {
        try {
            Car.parse(a, b, c, d);
            throw new AssertionError("Should reject invalid " + field);
        } catch (Car.InputError e) {
            if (!field.equals(e.field)) throw new AssertionError("Wrong field: " + e.field);
        }
    }
}
