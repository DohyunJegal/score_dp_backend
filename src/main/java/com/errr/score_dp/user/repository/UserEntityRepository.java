package com.errr.score_dp.user.repository;

import com.errr.score_dp.user.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserEntityRepository extends JpaRepository<UserEntity, Long> {
    
    Optional<UserEntity> findByIidxId(String iidxId);
    
    boolean existsByIidxId(String iidxId);
}