package com.aishop.common;

import java.util.regex.Pattern;

public final class HtmlSanitizer {
    private static final Pattern SCRIPT_OR_IFRAME = Pattern.compile(
            "<\\s*(script|iframe|object|embed|style|link|meta)[^>]*>.*?<\\s*/\\s*\\1\\s*>|<\\s*(script|iframe|object|embed|style|link|meta)[^>]*>",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );
    private static final Pattern EVENT_HANDLER = Pattern.compile(
            "\\s+on[a-z]+\\s*=\\s*(\"[^\"]*\"|'[^']*'|[^\\s>]+)",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern JS_PROTO = Pattern.compile(
            "(href|src)\\s*=\\s*([\"']?)\\s*(javascript|vbscript|data):[^\"'\\s>]*\\2",
            Pattern.CASE_INSENSITIVE
    );

    private HtmlSanitizer() {}

    public static String sanitize(String raw) {
        if (raw == null || raw.isBlank()) return "";
        String s = SCRIPT_OR_IFRAME.matcher(raw).replaceAll("");
        s = EVENT_HANDLER.matcher(s).replaceAll("");
        s = JS_PROTO.matcher(s).replaceAll("$1=\"#\"");
        return s.trim();
    }

    public static boolean isSafeUrl(String url) {
        if (url == null || url.isBlank()) return true;
        String u = url.trim().toLowerCase();
        return u.startsWith("https://") || u.startsWith("/");
    }
}
