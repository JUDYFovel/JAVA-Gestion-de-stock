package com.stock.util;

import java.lang.reflect.Field;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.*;

public class JsonUtil {
    public static String toJson(Object obj) {
        if (obj == null) return "null";
        if (obj instanceof String) return "\"" + escape((String) obj) + "\"";
        if (obj instanceof Number || obj instanceof Boolean) return obj.toString();
        if (obj instanceof Collection) {
            StringBuilder sb = new StringBuilder("[");
            boolean first = true;
            for (Object item : (Collection<?>) obj) {
                if (!first) sb.append(",");
                sb.append(toJson(item));
                first = false;
            }
            sb.append("]");
            return sb.toString();
        }
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Field f : obj.getClass().getDeclaredFields()) {
            try {
                f.setAccessible(true);
                Object val = f.get(obj);
                if (!first) sb.append(",");
                sb.append("\"").append(f.getName()).append("\":").append(toJson(val));
                first = false;
            } catch (Exception ignored) {}
        }
        sb.append("}");
        return sb.toString();
    }

    public static <T> List<T> fromJsonArray(String json, Class<T> clazz) {
        List<T> list = new ArrayList<>();
        json = json.trim();
        if (json.startsWith("[") && json.endsWith("]")) {
            json = json.substring(1, json.length() - 1).trim();
        }
        if (json.isEmpty() || "[]".equals(json)) return list;
        
        int brace = 0;
        StringBuilder item = new StringBuilder();
        for (char c : json.toCharArray()) {
            if (c == '{') brace++;
            else if (c == '}') brace--;
            item.append(c);
            if (brace == 0 && item.length() > 0) {
                list.add(fromJsonObject(item.toString(), clazz));
                item = new StringBuilder();
            }
        }
        return list;
    }

    @SuppressWarnings("unused")
    public static <T> T fromJsonObject(String json, Class<T> clazz) {
        try {
            T obj = clazz.getDeclaredConstructor().newInstance();
            json = json.trim().substring(1, json.length() - 1);
            String[] pairs = json.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)");
            for (String pair : pairs) {
                String[] kv = pair.split(":", 2);
                String key = kv[0].trim().replace("\"", "");
                String val = kv[1].trim().replace("\"", "");
                Field f = clazz.getDeclaredField(key);
                f.setAccessible(true);
                if (f.getType() == String.class) f.set(obj, val);
                else if (f.getType() == int.class || f.getType() == Integer.class) f.set(obj, Integer.parseInt(val));
            }
            return obj;
        } catch (Exception e) {
            return null;
        }
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    public static Connection getConnection() throws SQLException {
        String url = System.getenv("DB_URL");
        if (url == null) url = "jdbc:h2:mem:stockdb;DB_CLOSE_DELAY=-1";
        String user = System.getenv("DB_USER");
        if (user == null) user = "sa";
        String pass = System.getenv("DB_PASS");
        if (pass == null) pass = "";
        
        try {
            if (url.startsWith("jdbc:h2")) {
                Class.forName("org.h2.Driver");
            } else {
                Class.forName("com.mysql.cj.jdbc.Driver");
            }
        } catch (ClassNotFoundException e) {
            throw new SQLException("Driver not found", e);
        }
        return DriverManager.getConnection(url, user, pass);
    }
}