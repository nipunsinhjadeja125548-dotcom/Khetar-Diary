package com.khetardiary.app.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;
import com.khetardiary.app.R;
import com.khetardiary.app.util.Bg;
import com.khetardiary.app.util.Fmt;
import com.khetardiary.app.util.Prefs;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Optional online module: weather (Open-Meteo) and mandi prices (Agmarknet via data.gov.in). */
public class OnlineActivity extends BaseActivity {

    private static final String MANDI_KEY = "579b464db66ec23bdd000001cdd3946e44ce4aad7209ff7b23ac571b";
    private static final String MANDI_RESOURCE = "https://api.data.gov.in/resource/9ef84268-d588-465a-a308-a864a43d0070";

    private EditText etCity, etCommodity, etState, etDistrict;
    private TextView tvWeather, tvMandi;
    private MaterialButton btnWeather, btnMandi;
    private int weatherSeq, mandiSeq;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_online);
        setupToolbar();

        etCity = findViewById(R.id.etCity);
        etCommodity = findViewById(R.id.etCommodity);
        etState = findViewById(R.id.etState);
        etDistrict = findViewById(R.id.etDistrict);
        tvWeather = findViewById(R.id.tvWeather);
        tvMandi = findViewById(R.id.tvMandi);
        btnWeather = findViewById(R.id.btnWeather);
        btnMandi = findViewById(R.id.btnMandi);

        etCity.setText(Prefs.getWeatherCity(this));
        etCommodity.setText(Prefs.getMandiCommodity(this));
        etState.setText(Prefs.getMandiState(this));
        etDistrict.setText(Prefs.getMandiDistrict(this));

        btnWeather.setOnClickListener(v -> loadWeather());
        btnMandi.setOnClickListener(v -> loadMandi());
        findViewById(R.id.btnAgmarknet).setOnClickListener(v -> openAgmarknet());

        tvMandi.setText(R.string.online_mandi_hint);
        if (Fmt.clean(etCity.getText().toString()).isEmpty()) {
            tvWeather.setText(R.string.online_city_required);
        } else {
            loadWeather();
        }
    }

    // ------------------------------------------------------------------ Weather

    private void loadWeather() {
        final String city = Fmt.clean(etCity.getText().toString());
        if (city.isEmpty()) {
            toast(R.string.online_city_required);
            etCity.requestFocus();
            return;
        }
        Prefs.setWeatherCity(this, city);
        final int seq = ++weatherSeq;
        tvWeather.setText(R.string.online_weather_loading);
        btnWeather.setEnabled(false);
        Bg.io(() -> {
            String text;
            try {
                String geo = httpGet("https://geocoding-api.open-meteo.com/v1/search?name="
                        + URLEncoder.encode(city, "UTF-8") + "&count=1&language=en&format=json");
                JSONObject geoJson = new JSONObject(geo);
                JSONArray results = geoJson.optJSONArray("results");
                if (results == null || results.length() == 0) throw new Exception("place not found");
                JSONObject place = results.getJSONObject(0);
                double lat = place.getDouble("latitude");
                double lon = place.getDouble("longitude");
                String placeName = place.optString("name", city);
                String country = place.optString("country", "");

                String url = String.format(Locale.US,
                        "https://api.open-meteo.com/v1/forecast?latitude=%f&longitude=%f"
                                + "&current=temperature_2m,relative_humidity_2m,wind_speed_10m,weather_code"
                                + "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max"
                                + "&timezone=auto&forecast_days=2", lat, lon);
                JSONObject w = new JSONObject(httpGet(url));
                JSONObject cur = w.getJSONObject("current");
                JSONObject daily = w.getJSONObject("daily");

                double temp = cur.optDouble("temperature_2m", 0);
                double hum = cur.optDouble("relative_humidity_2m", 0);
                double wind = cur.optDouble("wind_speed_10m", 0);
                int wcode = cur.optInt("weather_code", 0);

                JSONArray codes = daily.optJSONArray("weather_code");
                JSONArray maxs = daily.optJSONArray("temperature_2m_max");
                JSONArray mins = daily.optJSONArray("temperature_2m_min");
                JSONArray rains = daily.optJSONArray("precipitation_probability_max");

                StringBuilder sb = new StringBuilder();
                sb.append(placeName);
                if (!country.isEmpty()) sb.append(", ").append(country);
                sb.append("\n");
                sb.append(getString(R.string.online_today)).append(": ").append(weatherLabel(wcode));
                if (maxs != null && mins != null && maxs.length() > 0 && mins.length() > 0) {
                    sb.append(", ").append(Math.round(mins.optDouble(0, 0))).append("° – ")
                            .append(Math.round(maxs.optDouble(0, 0))).append("°");
                }
                sb.append("\n").append(getString(R.string.online_temp)).append(": ")
                        .append(Math.round(temp)).append("°C");
                sb.append("\n").append(getString(R.string.online_humidity)).append(": ")
                        .append(Math.round(hum)).append("%");
                sb.append("\n").append(getString(R.string.online_wind)).append(": ")
                        .append(Math.round(wind)).append(" km/h");
                if (rains != null && rains.length() > 0) {
                    sb.append("\n").append(getString(R.string.online_rain)).append(": ")
                            .append(rains.optInt(0, 0)).append("%");
                }
                if (codes != null && codes.length() > 1) {
                    sb.append("\n").append(getString(R.string.online_tomorrow)).append(": ")
                            .append(weatherLabel(codes.optInt(1, 0)));
                    if (maxs != null && mins != null && maxs.length() > 1 && mins.length() > 1) {
                        sb.append(", ").append(Math.round(mins.optDouble(1, 0))).append("° – ")
                                .append(Math.round(maxs.optDouble(1, 0))).append("°");
                    }
                }
                text = sb.toString();
            } catch (Exception e) {
                text = null;
            }
            final String result = text;
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed() || seq != weatherSeq) return;
                btnWeather.setEnabled(true);
                tvWeather.setText(result != null ? result : getString(R.string.online_weather_error));
            });
        });
    }

    private String weatherLabel(int code) {
        int res;
        if (code == 0) res = R.string.wcode_clear;
        else if (code >= 1 && code <= 3) res = R.string.wcode_partly;
        else if (code == 45 || code == 48) res = R.string.wcode_fog;
        else if (code >= 51 && code <= 57) res = R.string.wcode_drizzle;
        else if (code >= 61 && code <= 67) res = R.string.wcode_rain;
        else if (code >= 71 && code <= 77) res = R.string.wcode_snow;
        else if (code >= 80 && code <= 82) res = R.string.wcode_showers;
        else if (code == 85 || code == 86) res = R.string.wcode_snow;
        else if (code >= 95) res = R.string.wcode_thunder;
        else res = R.string.wcode_partly;
        return getString(res);
    }

    // ------------------------------------------------------------------ Mandi prices

    private void loadMandi() {
        final String commodity = Fmt.clean(etCommodity.getText().toString());
        if (commodity.isEmpty()) {
            toast(R.string.online_mandi_invalid);
            etCommodity.requestFocus();
            return;
        }
        final String state = Fmt.clean(etState.getText().toString());
        final String district = Fmt.clean(etDistrict.getText().toString());
        Prefs.setMandiCommodity(this, commodity);
        Prefs.setMandiState(this, state);
        Prefs.setMandiDistrict(this, district);
        final int seq = ++mandiSeq;
        tvMandi.setText(R.string.online_mandi_loading);
        btnMandi.setEnabled(false);
        Bg.io(() -> {
            String text;
            try {
                StringBuilder url = new StringBuilder(MANDI_RESOURCE)
                        .append("?api-key=").append(MANDI_KEY)
                        .append("&format=json&limit=100")
                        .append("&filters%5Bcommodity%5D=").append(URLEncoder.encode(commodity, "UTF-8"));
                if (!state.isEmpty()) {
                    url.append("&filters%5Bstate%5D=").append(URLEncoder.encode(state, "UTF-8"));
                }
                if (!district.isEmpty()) {
                    url.append("&filters%5Bdistrict%5D=").append(URLEncoder.encode(district, "UTF-8"));
                }
                JSONObject root = new JSONObject(httpGet(url.toString()));
                JSONArray records = root.optJSONArray("records");
                if (records == null || records.length() == 0) {
                    text = "";
                } else {
                    StringBuilder sb = new StringBuilder();
                    int count = Math.min(records.length(), 30);
                    for (int i = 0; i < count; i++) {
                        JSONObject r = records.getJSONObject(i);
                        if (i > 0) sb.append("\n\n");
                        sb.append(r.optString("commodity", commodity)).append(" — ")
                                .append(r.optString("market", "")).append(", ")
                                .append(r.optString("district", ""));
                        String date = r.optString("arrival_date", "");
                        if (!date.isEmpty()) sb.append(" (").append(date).append(")");
                        sb.append("\n").append(getString(R.string.mandi_min)).append(" ₹")
                                .append(r.optString("min_price", "-"))
                                .append(" • ").append(getString(R.string.mandi_max)).append(" ₹")
                                .append(r.optString("max_price", "-"))
                                .append(" • ").append(getString(R.string.mandi_modal)).append(" ₹")
                                .append(r.optString("modal_price", "-"));
                    }
                    text = sb.toString();
                }
            } catch (Exception e) {
                text = null;
            }
            final String result = text;
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed() || seq != mandiSeq) return;
                btnMandi.setEnabled(true);
                if (result == null) tvMandi.setText(R.string.online_mandi_error);
                else if (result.isEmpty()) tvMandi.setText(R.string.online_mandi_empty);
                else tvMandi.setText(result);
            });
        });
    }

    private void openAgmarknet() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://agmarknet.gov.in/")));
        } catch (Exception e) {
            toast(R.string.error_generic);
        }
    }

    private static String httpGet(String urlStr) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(urlStr).openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(15000);
        c.setRequestProperty("Accept", "application/json");
        c.setRequestProperty("User-Agent", "KhetarDiary/1.2");
        try {
            int code = c.getResponseCode();
            InputStream is = code >= 200 && code < 300 ? c.getInputStream() : c.getErrorStream();
            if (is == null) throw new Exception("HTTP " + code);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = is.read(buf)) > 0) bo.write(buf, 0, n);
            is.close();
            if (code < 200 || code >= 300) throw new Exception("HTTP " + code);
            return new String(bo.toByteArray(), StandardCharsets.UTF_8);
        } finally {
            c.disconnect();
        }
    }
}
