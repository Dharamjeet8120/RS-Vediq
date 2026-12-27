package com.rsvediq.util;

import java.text.Normalizer;
import java.util.Locale;

/** Small helpers for cleaning user input. */
public final class Texts {

    private Texts() {
    }

    /** Trims; returns null for blank strings. */
    public static String clean(String s) {
        if (s == null) {
            return null;
        }
        String t = s.strip();
        return t.isEmpty() ? null : t;
    }

    /** Trims and cuts to a maximum length. */
    public static String clip(String s, int max) {
        String t = clean(s);
        if (t == null) {
            return null;
        }
        return t.length() > max ? t.substring(0, max) : t;
    }

    /** "Women's Low-cut Socks!" -> "womens-low-cut-socks" */
    public static String slugify(String s) {
        if (s == null) {
            return "";
        }
        String n = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        n = n.toLowerCase(Locale.ROOT).replace("&", " and ").replace("'", "").replace("’", "");
        n = n.replaceAll("[^a-z0-9]+", "-").replaceAll("(^-+|-+$)", "");
        return n.length() > 90 ? n.substring(0, 90).replaceAll("-+$", "") : n;
    }

    public static String orDefault(String s, String fallback) {
        String t = clean(s);
        return t == null ? fallback : t;
    }

    /** Safe file name for stored images. */
    public static String fileName(String original) {
        String name = original == null ? "image" : original.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1);
        String ext = "";
        int dot = name.lastIndexOf('.');
        if (dot > 0) {
            ext = name.substring(dot + 1).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
            name = name.substring(0, dot);
        }
        String base = slugify(name);
        if (base.isEmpty()) {
            base = "image";
        }
        if (base.length() > 80) {
            base = base.substring(0, 80);
        }
        return ext.isEmpty() ? base : base + "." + ext;
    }
}
