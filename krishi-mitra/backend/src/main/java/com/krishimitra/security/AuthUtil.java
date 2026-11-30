package com.krishimitra.security;

import org.springframework.security.core.Authentication;

public final class AuthUtil {
    private AuthUtil() {}
    public static Long farmerId(Authentication a) { return Long.parseLong(a.getName()); }
}
