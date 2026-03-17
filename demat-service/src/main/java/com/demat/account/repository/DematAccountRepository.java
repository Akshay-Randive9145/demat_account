package com.demat.account.repository;

import com.demat.account.entity.DematAccount;
import com.demat.account.entity.DematAccount.AccountStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DematAccountRepository extends MongoRepository<DematAccount, String> {

    Optional<DematAccount> findByAccId(String accId);

    Optional<DematAccount> findByPanNumber(String panNumber);

    List<DematAccount> findByCustId(String custId);

    Page<DematAccount> findByCustId(String custId, Pageable pageable);

     boolean existsByPanNumber(String panNumber);

    boolean existsByAccId(String accId);

    boolean existsByMobileNumber(String mobileNumber);

    Page<DematAccount> findByStatus(AccountStatus status, Pageable pageable);

    @Query("{ 'status': ?0, 'kyc_status': ?1 }")
    Page<DematAccount> findByStatusAndKycStatus(String status, String kycStatus, Pageable pageable);

    @Query("{ $or: [ { 'email': ?0 }, { 'mobile_number': ?0 } ] }")
    Optional<DematAccount> findByEmailOrMobile(String identifier);

    long countByCustId(String custId);
}
