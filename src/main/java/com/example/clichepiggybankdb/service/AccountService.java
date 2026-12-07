package com.example.clichepiggybankdb.service;

import com.example.clichepiggybankdb.exceptions.AccountNotFoundException;
import com.example.clichepiggybankdb.exceptions.ForbiddenException;
import com.example.clichepiggybankdb.exceptions.InquirerNotFoundException;
import com.example.clichepiggybankdb.model.Account;
import com.example.clichepiggybankdb.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.UUID;

@Service
public class AccountService {
    private static final Logger log = LoggerFactory.getLogger(AccountService.class);

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;

    public AccountService(
            AccountRepository accountRepository,
            UserRepository userRepository,
            RoleRepository roleRepository
    ) {
        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
    }

    public List<Account> getAll() throws InquirerNotFoundException, ForbiddenException {
        log.info("get all accounts");
        return accountRepository.findAll();
    }

    public Account get(UUID accountId) throws AccountNotFoundException {
        log.info("get account");
        return accountRepository
                .findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));
    }

    @Transactional
    public Account reset(UUID accountId, UUID inquirerId) throws InquirerNotFoundException, ForbiddenException, AccountNotFoundException {
        log.info("resetting account");
        if(!userRepository.existsById(inquirerId)) {
            log.error("inquirer not found");
            throw new InquirerNotFoundException(accountId);
        }
        if (!UserService.isAdmin(roleRepository.findByUserGuid(inquirerId))) {
            log.error("inquirer lacking rights");
            throw new ForbiddenException(inquirerId);
        }
        Account current = accountRepository
                .findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));
        current.setBalance(0);
        return accountRepository.save(current);
    }
}
