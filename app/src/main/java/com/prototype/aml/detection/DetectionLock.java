package com.prototype.aml.detection;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;

/** 서버가 여러 대여도 같은 고객이나 업체의 탐지는 한 번에 하나만 돌게 한다. 잠금은 트랜잭션이 끝나면 풀린다. */
@Component
class DetectionLock {
    private final EntityManager em;

    DetectionLock(EntityManager em) { this.em = em; }

    void acquire(String key) {
        em.createNativeQuery("insert into detection_lock (lock_key) values (:key) on conflict do nothing")
                .setParameter("key", key).executeUpdate();
        em.createNativeQuery("select lock_key from detection_lock where lock_key = :key for update")
                .setParameter("key", key).getSingleResult();
    }
}
