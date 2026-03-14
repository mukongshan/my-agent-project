package org.backend.javabackend.repository;

import org.backend.javabackend.entity.Message;
import org.backend.javabackend.entity.Session;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {
    List<Message> findBySessionOrderByTimestampAsc(Session session);
    void deleteBySession(Session session);
}
