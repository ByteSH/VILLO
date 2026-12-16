package com.connect.villo.repository;

import com.connect.villo.entity.User;
import com.connect.villo.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByPhone(String phone);

    boolean existsByPhone(String phone);

    long countByRole(Role role);
}
