package tw.edu.hw9.weather;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONException;
import org.json.JSONObject;

final class WeatherClient {
    static final class Weather {
        final String description;
        final double temperature, feelsLike, wind;
        final int humidity;
        final long updated;
        Weather(String description, double temperature, double feelsLike, double wind,
                int humidity, long updated) {
            this.description = description;
            this.temperature = temperature;
            this.feelsLike = feelsLike;
            this.wind = wind;
            this.humidity = humidity;
            this.updated = updated;
        }
    }
    static final class HttpFailure extends IOException {
        private static final long serialVersionUID = 1L;
        final int status;
        HttpFailure(int status) { this.status = status; }
    }
    static String coordinates(City city) {
        return String.format(Locale.US, "lat=%.4f&lon=%.4f", city.lat, city.lon);
    }
    static Weather load(City city, String key) throws IOException, JSONException {
        String url = "https://api.openweathermap.org/data/2.5/weather?" + coordinates(city)
                + "&units=metric&lang=zh_tw&appid=" + URLEncoder.encode(key, "UTF-8");
        HttpsURLConnection c = (HttpsURLConnection) new URL(url).openConnection();
        c.setInstanceFollowRedirects(false); // Never forward the key to another host.
        c.setConnectTimeout(7000);
        c.setReadTimeout(8000);
        c.setRequestProperty("Accept", "application/json");
        try {
            int status = c.getResponseCode();
            if (status != 200) throw new HttpFailure(status);
            StringBuilder body = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    c.getInputStream(), StandardCharsets.UTF_8))) {
                for (String line; (line = reader.readLine()) != null; ) {
                    body.append(line);
                    if (body.length() > 65536) throw new IOException("Response too large");
                }
            }
            return parse(body.toString());
        } finally {
            c.disconnect();
        }
    }
    static Weather parse(String body) throws JSONException {
        JSONObject root = new JSONObject(body);
        JSONObject main = root.getJSONObject("main");
        double temp = main.getDouble("temp");
        double feels = main.getDouble("feels_like");
        int humidity = main.getInt("humidity");
        double wind = root.getJSONObject("wind").getDouble("speed");
        long updated = root.getLong("dt");
        if (!Double.isFinite(temp) || !Double.isFinite(feels) || !Double.isFinite(wind)
                || wind < 0 || humidity < 0 || humidity > 100 || updated <= 0) {
            throw new JSONException("Invalid weather data");
        }
        return new Weather(root.getJSONArray("weather").getJSONObject(0).getString("description"),
                temp, feels, wind, humidity, updated);
    }
}
