package tw.edu.hw8.usedcar;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.ArrayList;
import java.util.List;

final class CarDatabase extends SQLiteOpenHelper {
    static final String TABLE = "cars";
    static final String BRAND = "brand";
    static final String MODEL = "model";
    static final String YEAR = "year";
    static final String PRICE = "price";
    static final String CREATE_TABLE = "CREATE TABLE cars ("
            + "brand TEXT NOT NULL COLLATE NOCASE PRIMARY KEY CHECK (length(trim(brand)) > 0), "
            + "model TEXT NOT NULL CHECK (length(trim(model)) > 0), "
            + "year INTEGER NOT NULL CHECK (year >= 1886), "
            + "price INTEGER NOT NULL CHECK (price > 0))";
    static final String WITH_KEY = "brand = ?";
    static final String MATCH_TERM = "instr(lower(brand), lower(?)) > 0 OR "
            + "instr(lower(model), lower(?)) > 0 OR "
            + "instr(CAST(year AS TEXT), ?) > 0 OR "
            + "instr(CAST(price AS TEXT), ?) > 0";

    CarDatabase(Context context) { super(context, "used_cars.db", null, 1); }

    @Override public void onCreate(SQLiteDatabase db) { db.execSQL(CREATE_TABLE); }
    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        throw new IllegalStateException("需要資料庫升級程式：" + oldVersion + " → " + newVersion);
    }

    void add(Car car) { getWritableDatabase().insertOrThrow(TABLE, null, values(car)); }

    boolean edit(String originalBrand, Car car) {
        return getWritableDatabase().update(TABLE, values(car), WITH_KEY,
                new String[] { originalBrand }) == 1;
    }

    boolean remove(String originalBrand) {
        return getWritableDatabase().delete(TABLE, WITH_KEY, new String[] { originalBrand }) == 1;
    }

    List<Car> find(String keyword) {
        String term = keyword.trim();
        if (term.matches("[0-9]+(?:,[0-9]+)+")) term = term.replace(",", "");
        boolean all = term.isEmpty();
        List<Car> cars = new ArrayList<>();
        try (Cursor rows = getReadableDatabase().query(TABLE,
                new String[] { BRAND, MODEL, YEAR, PRICE },
                all ? null : MATCH_TERM, all ? null : new String[] {term, term, term, term},
                null, null, BRAND + " COLLATE NOCASE ASC")) {
            while (rows.moveToNext()) {
                cars.add(new Car(rows.getString(0), rows.getString(1),
                        rows.getInt(2), rows.getLong(3)));
            }
        }
        return cars;
    }

    private ContentValues values(Car car) {
        ContentValues fields = new ContentValues();
        fields.put(BRAND, car.brand);
        fields.put(MODEL, car.model);
        fields.put(YEAR, car.year);
        fields.put(PRICE, car.price);
        return fields;
    }
}
