package org.backend.javabackend.repository;

import org.backend.javabackend.entity.Session;
import org.backend.javabackend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SessionRepository extends JpaRepository<Session, Long> {
    Optional<Session> findBySessionId(String sessionId);
    List<Session> findByUserOrderByUpdatedAtDesc(User user);
}
