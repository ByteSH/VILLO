package com.connect.villo.security;

import com.connect.villo.enums.Role;

/** Authenticated caller stored in the SecurityContext (built from JWT claims). */
public record AuthUser(Long id, String phone, Role role) {
}
