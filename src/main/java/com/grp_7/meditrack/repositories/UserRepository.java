package com.grp_7.meditrack.repositories;

import com.grp_7.meditrack.entities.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, String> {

    boolean existsByEmail(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByUserId(String userId);

    Optional<User> findByUserId(String userId);

}
