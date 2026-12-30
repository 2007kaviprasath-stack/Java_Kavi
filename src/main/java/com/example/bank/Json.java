package com.example.bank;


import java.util.Map;

public class Json {

    public static String stringify(Object value) {

        if (value == null) return "null";

        if (value instanceof String ||
            value instanceof Character ||
            value instanceof Enum<?>) {
            return quote(value.toString());
        }

        if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        }

        if (value instanceof Map<?, ?>) {
            StringBuilder result = new StringBuilder("{");

            for (Map.Entry<?, ?> entry :
                    ((Map<?, ?>) value).entrySet()) {

                if (result.length() > 1) result.append(",");

                result.append(quote(entry.getKey().toString()))
                      .append(":")
                      .append(stringify(entry.getValue()));
            }

            return result.append("}").toString();
        }

        if (value instanceof Iterable<?>) {
            StringBuilder result = new StringBuilder("[");

            for (Object item : (Iterable<?>) value) {
                if (result.length() > 1) result.append(",");
                result.append(stringify(item));
            }

            return result.append("]").toString();
        }

        return quote(value.toString());
    }

    private static String quote(String value) {
        return "\"" + value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t")
                + "\"";
    }
}


