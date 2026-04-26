package com.grp_7.meditrack.entities;


import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
/** Entity class for USERS - DOCTOR, NURSE, ADMIN
 * all the records will be stored in sql database **/
@Entity
@Table(
        name = "users",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_users_user_id", columnNames = "user_id")
        }
)
@NoArgsConstructor
@Data
public class User {


    @Id
    @Column(name = "email", nullable = false)
    private String email;

    @Column(name = "user_id", nullable = false, unique = true)
    private String userId;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private String firstName;

    @Column(nullable = false)
    private String lastName;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id", referencedColumnName = "email"))
    @jakarta.persistence.Column(name = "role")
    private List<String> roles;

    @Column(nullable = false)
    private String status;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    public User(String firstName, String lastName, String status, String password, String email, String userId, List<String> roles) {

        this.email = email;
        this.userId = userId;
        this.password = password;
        this.firstName = firstName;
        this.lastName = lastName;
        this.roles = roles;
        this.status = status;
    }
}

