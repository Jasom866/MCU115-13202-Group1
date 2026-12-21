package tw.edu.hw8.usedcar;

import java.util.Calendar;

final class Car {
    final String brand;
    final String model;
    final int year;
    final long price;

    Car(String brand, String model, int year, long price) {
        this.brand = brand;
        this.model = model;
        this.year = year;
        this.price = price;
    }

    static Car parse(String brandValue, String modelValue, String yearValue, String priceValue) {
        String brand = brandValue.trim();
        String model = modelValue.trim();
        String yearText = yearValue.trim();
        String priceText = priceValue.trim().replace(",", "");
        if (brand.isEmpty()) throw new InputError("brand", "請輸入廠牌");
        if (brand.length() > 60) throw new InputError("brand", "廠牌最多 60 字");
        if (model.isEmpty()) throw new InputError("model", "請輸入車型");
        if (model.length() > 60) throw new InputError("model", "車型最多 60 字");
        int maxYear = Calendar.getInstance().get(Calendar.YEAR) + 1;
        if (!yearText.matches("[0-9]{4}")) throw new InputError("year", "請輸入 4 位數年份");
        int year = Integer.parseInt(yearText);
        if (year < 1886 || year > maxYear)
            throw new InputError("year", "年份須介於 1886 至 " + maxYear);
        if (!priceText.matches("[0-9]{1,12}"))
            throw new InputError("price", "請輸入正整數價格（新台幣）");
        long price = Long.parseLong(priceText);
        if (price == 0) throw new InputError("price", "價格須大於 0");
        return new Car(brand, model, year, price);
    }

    static final class InputError extends IllegalArgumentException {
        final String field;
        InputError(String field, String message) { super(message); this.field = field; }
    }
}
