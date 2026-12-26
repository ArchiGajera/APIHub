package com.apihub.gateway;

/** Matches a request path against a template like /users/{id}. Encoded and dot segments are refused. */
public final class EndpointPath {
    private EndpointPath() {}

    public static boolean matches(String template, String path) {
        if (!path.matches("/[A-Za-z0-9_./~-]*")) return false;
        var want = template.split("/", -1);
        var got = path.split("/", -1);
        if (want.length != got.length) return false;
        for (int i = 0; i < want.length; i++) {
            if (got[i].equals(".") || got[i].equals("..")) return false;
            boolean variable = want[i].startsWith("{") && want[i].endsWith("}");
            if (variable ? got[i].isEmpty() : !want[i].equals(got[i])) return false;
        }
        return true;
    }
}
