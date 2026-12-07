package com.example.clichepiggybankdb.service;

import com.example.clichepiggybankdb.exceptions.*;
import com.example.clichepiggybankdb.model.Account;
import com.example.clichepiggybankdb.model.Like;
import com.example.clichepiggybankdb.model.Role;
import com.example.clichepiggybankdb.model.Sanction;
import com.example.clichepiggybankdb.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class SanctionService {
    private static final Logger log = LoggerFactory.getLogger(SanctionService.class);

    private final SanctionRepository sanctionRepository;
    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final RoleRepository roleRepository;
    private final LikeRepository likeRepository;

    public SanctionService(
            SanctionRepository sanctionRepository,
            UserRepository userRepository,
            AccountRepository accountRepository,
            RoleRepository roleRepository,
            LikeRepository likeRepository
    ) {
        this.sanctionRepository = sanctionRepository;
        this.userRepository = userRepository;
        this.accountRepository = accountRepository;
        this.roleRepository = roleRepository;
        this.likeRepository = likeRepository;
    }

    @Transactional
    public Sanction create(Sanction newSanction, UUID inquirerId) throws UserNotFoundException, InquirerNotFoundException, ForbiddenException {
        log.info("creating sanction");
        if(!userRepository.existsById(newSanction.getReceiverGuid())) {
            log.error("user not found");
            throw new UserNotFoundException(newSanction.getReceiverGuid());
        }
        if(!userRepository.existsById(inquirerId)) {
            log.error("inquirer not found");
            throw new InquirerNotFoundException(inquirerId);
        }

        List<Role> inquirerRoles = roleRepository.findByUserGuid(inquirerId);

        if (!UserService.isAdmin(inquirerRoles) && !UserService.isUser(inquirerRoles)) {
            log.error("inquirer lacking rights");
            throw new ForbiddenException(inquirerId);
        }

        newSanction.setReporterGuid(inquirerId);
        newSanction.setLikesNumber(0);
        newSanction.setLiked(Boolean.FALSE);
        newSanction.setDatetime(new Date());

        if (accountRepository.findByOwnerGuid(newSanction.getReceiverGuid()).isEmpty()) {
            Account toBeSaved = new Account();
            toBeSaved.setOwnerGuid(newSanction.getReceiverGuid());
            toBeSaved.setBalance(0);
            accountRepository.save(toBeSaved);
        }
        Account toBeCharged = accountRepository.findByOwnerGuid(newSanction.getReceiverGuid()).getFirst();
        toBeCharged.setBalance(toBeCharged.getBalance() + newSanction.getAmount().amount());
        accountRepository.save(toBeCharged);
        return sanctionRepository.save(newSanction);
    }

    public Page<Sanction> getPage( String sort,
                             String order,
                             Integer size,
                             Integer page,
                             UUID inquirerId) throws InquirerNotFoundException, ForbiddenException {
        log.info("getting sanctions page");
        if(!userRepository.existsById(inquirerId)) {
            log.error("inquirer not found");
            throw new InquirerNotFoundException(inquirerId);
        }
        if (!UserService.isUser(roleRepository.findByUserGuid(inquirerId))) {
            log.error("inquirer lacking rights");
            throw new ForbiddenException(inquirerId);
        }
        String sanitizedSort;
        if (sort.equals("likes")) {
            sanitizedSort = "likesNumber";
        } else {
            sanitizedSort = "datetime";
        }
        Sort sanitizedSortOrder;
        if (order.toUpperCase(Locale.ROOT).equals("ASC")) {
            sanitizedSortOrder = Sort.by(sanitizedSort).ascending();
        } else {
            sanitizedSortOrder = Sort.by(sanitizedSort).descending();
        }

        PageRequest pageRequest = PageRequest.of(
                page,
                size,
                sanitizedSortOrder
        );
        Page<Sanction> sanctionsPage = sanctionRepository.findAll(pageRequest);
        sanctionsPage.getContent().forEach(s -> {
            if (likeRepository.existsByLikedGuidAndLikerGuid(s.getId(), inquirerId)) {
                s.setLiked(Boolean.TRUE);
            } else {
                s.setLiked(Boolean.FALSE);
            }
        });
        return sanctionsPage;
    }

    public Sanction get(UUID sanctionId, UUID inquirerId) throws SanctionNotFoundException, InquirerNotFoundException, ForbiddenException {
        log.info("getting sanction");
        if(!userRepository.existsById(inquirerId)) {
            log.error("inquirer not found");
            throw new InquirerNotFoundException(inquirerId);
        }
        if (!UserService.isUser(roleRepository.findByUserGuid(inquirerId))) {
            log.error("inquirer lacking rights");
            throw new ForbiddenException(inquirerId);
        }
        Sanction sanction = sanctionRepository.findById(sanctionId)
                .orElseThrow(() -> new SanctionNotFoundException(sanctionId));
        if (likeRepository.existsByLikedGuidAndLikerGuid(sanction.getId(), inquirerId)) {
            sanction.setLiked(Boolean.TRUE);
        } else {
            sanction.setLiked(Boolean.FALSE);
        }
        return sanction;
    }

    @Transactional
    public Sanction like(UUID sanctionId, UUID inquirerId) throws SanctionNotFoundException, InquirerNotFoundException, ForbiddenException, AlreadyLikedException {
        log.info("liking sanction");
        Sanction updatableSanction = sanctionRepository.findById(sanctionId)
                .orElseThrow(() -> new SanctionNotFoundException(sanctionId));
        if(!userRepository.existsById(inquirerId)) {
            log.error("inquirer not found");
            throw new InquirerNotFoundException(inquirerId);
        }
        if (!UserService.isUser(roleRepository.findByUserGuid(inquirerId))) {
            log.error("inquirer lacking rights");
            throw new ForbiddenException(inquirerId);
        }
        if(likeRepository.existsByLikedGuidAndLikerGuid(sanctionId, inquirerId)) {
            log.error("sanction already liked");
            throw new AlreadyLikedException(sanctionId, inquirerId);
        }
        Like newLike = new Like();
        newLike.setLikedGuid(sanctionId);
        newLike.setLikerGuid(inquirerId);
        updatableSanction.setLikesNumber(updatableSanction.getLikesNumber() + 1);
        sanctionRepository.save(updatableSanction);
        likeRepository.save(newLike);
        updatableSanction.setLiked(Boolean.TRUE);
        return updatableSanction;
    }

    @Transactional
    public Sanction unlike(UUID sanctionId, UUID inquirerId) throws SanctionNotFoundException, InquirerNotFoundException, ForbiddenException {
        log.info("unliking sanction");
        Sanction updatableSanction = sanctionRepository.findById(sanctionId)
                .orElseThrow(() -> new SanctionNotFoundException(sanctionId));
        if(!userRepository.existsById(inquirerId)) {
            log.error("inquirer not found");
            throw new InquirerNotFoundException(inquirerId);
        }
        if (!UserService.isUser(roleRepository.findByUserGuid(inquirerId))) {
            log.error("inquirer lacking rights");
            throw new ForbiddenException(inquirerId);
        }
        if(!likeRepository.existsByLikedGuidAndLikerGuid(sanctionId, inquirerId)) {
            log.error("like not found");
            throw new LikeNotFoundException(sanctionId, inquirerId);
        }
        Like deletableLike = likeRepository.findByLikedGuidAndLikerGuid(sanctionId, inquirerId).get();
        updatableSanction.setLikesNumber(updatableSanction.getLikesNumber() - 1);
        updatableSanction.setLiked(Boolean.FALSE);
        likeRepository.delete(deletableLike);
        return sanctionRepository.save(updatableSanction);
    }
}
