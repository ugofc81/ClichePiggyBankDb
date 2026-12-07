package com.example.clichepiggybankdb.service;

import com.example.clichepiggybankdb.exceptions.*;
import com.example.clichepiggybankdb.model.Account;
import com.example.clichepiggybankdb.model.Role;
import com.example.clichepiggybankdb.model.User;
import com.example.clichepiggybankdb.repository.AccountRepository;
import com.example.clichepiggybankdb.repository.RoleRepository;
import com.example.clichepiggybankdb.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class UserService {
    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final UserRepository userRepository;
    private final RoleRepository rolesRepository;
    private final AccountRepository accountRepository;

    // Inject the Repository bean directly
    public UserService(
            UserRepository userRepository,
            RoleRepository rolesRepository,
            AccountRepository accountRepository
    ) {
        this.userRepository = userRepository;
        this.rolesRepository = rolesRepository;
        this.accountRepository = accountRepository;
    }

    public User get(UUID userId) throws UserNotFoundException {
        log.info("getting user");
        return userRepository.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
    }

    public List<User> getAll() {
        log.info("getting users list");
        return userRepository.findAll();
    }

    @Transactional
    public User create(User newUser, UUID inquirerId) throws InquirerNotFoundException, ForbiddenException {
        log.info("creating user");
        if (!userRepository.existsById(inquirerId)) {
            log.error("inquirer not found");
            throw new InquirerNotFoundException(inquirerId);
        }
        if (!isAdmin(rolesRepository.findByUserGuid(inquirerId))) {
            log.error("inquirer lacking rights");
            throw new ForbiddenException(inquirerId);
        }

        User u = userRepository.save(newUser);

        newUser.getRoles().forEach(role -> {
            Role newRole = new Role();
            newRole.setRole(role);
            newRole.setUserGuid(u.getId());
            rolesRepository.save(newRole);
        });

        return newUser;
    }

    @Transactional
    public User delete(UUID userId, UUID inquirerId) throws InquirerNotFoundException, ForbiddenException {
        log.info("deleting user");
        if (!userRepository.existsById(inquirerId)) {
            log.error("inquirer not found");
            throw new InquirerNotFoundException(inquirerId);
        }
        if (!isAdmin(rolesRepository.findByUserGuid(inquirerId))) {
            log.error("inquirer lacking rights");
            throw new ForbiddenException(inquirerId);
        }
        if (userId.equals(inquirerId)) {
            log.error("the user is trying to delete himself");
            throw new ForbiddenException(inquirerId);
        }
        User toBeDeleted = userRepository
                .findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));

        List<Account> toBeVerified = accountRepository.findByOwnerGuid(userId);
        if (!toBeVerified.isEmpty()) {
            if (toBeVerified.getFirst().getBalance() > 0) {
                log.error("trying to delete a user with outstanding balance");
                throw new AccountNotEmptyException(toBeVerified.getFirst().getId());
            } else {
                accountRepository.deleteById(toBeVerified.getFirst().getId());
            }
        }
        List<Role> rolesToBeDeleted = rolesRepository.findByUserGuid(userId);
        rolesToBeDeleted.forEach(rolesRepository::delete);
        userRepository.deleteById(userId);
        return toBeDeleted;
    }

    @Transactional
    public User register(User newUser) throws InquirerNotFoundException, ForbiddenException {
        log.info("registering new administrator");
        List<User> users = userRepository.findAll();
        if (!users.isEmpty()) {
            log.error("registration already took place");
            throw new GoneException("first registering");
        }

        //the first user is user and admin.
        List<String> roles = new ArrayList<>();
        roles.add("user");
        roles.add("admin");
        newUser.setRoles(roles);
        User u = userRepository.save(newUser);

        newUser.getRoles().forEach(role -> {
            Role newRole = new Role();
            newRole.setRole(role);
            newRole.setUserGuid(u.getId());
            rolesRepository.save(newRole);
        });

        return newUser;
    }

    public static boolean isAdmin(List<Role> roles) {
        return roles.stream().anyMatch(role -> role.getRole().equals("admin"));
    }

    public static boolean isUser(List<Role> roles) {
        return roles.stream().anyMatch(role -> role.getRole().equals("user"));
    }
}
