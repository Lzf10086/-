package com.petvaccine.vaccineservice.service;

import java.util.Map;

/**
 * 联表查询结果（Map）到强类型视图的取值辅助。
 */
public final class Row {

    private Row() {
    }

    public static String str(Map<String, Object> row, String key) {
        Object v = row.get(key);
        return v == null ? null : String.valueOf(v);
    }

    public static Long lng(Map<String, Object> row, String key) {
        Object v = row.get(key);
        if (v == null) {
            return null;
        }
        return v instanceof Number n ? n.longValue() : Long.parseLong(String.valueOf(v));
    }

    public static Integer intg(Map<String, Object> row, String key) {
        Long v = lng(row, key);
        return v == null ? null : v.intValue();
    }
}
