package org.backend.javabackend.service;

import org.backend.javabackend.entity.Session;
import org.backend.javabackend.entity.User;
import org.backend.javabackend.exception.ForbiddenException;
import org.backend.javabackend.exception.ResourceNotFoundException;
import org.backend.javabackend.repository.MessageRepository;
import org.backend.javabackend.repository.SessionRepository;
import org.backend.javabackend.util.IdGenerator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SessionService {

    private final SessionRepository sessionRepository;
    private final MessageRepository messageRepository;

    public SessionService(SessionRepository sessionRepository,
                          MessageRepository messageRepository) {
        this.sessionRepository = sessionRepository;
        this.messageRepository = messageRepository;
    }

    @Transactional
    public Session create(User user, String title) {
        Session s = Session.builder()
                .sessionId(IdGenerator.generateSessionId())
                .user(user)
                .title(title != null && !title.isBlank() ? title : "新对话")
                .build();
        return sessionRepository.save(s);
    }

    public List<Session> listByUser(User user) {
        return sessionRepository.findByUserOrderByUpdatedAtDesc(user);
    }

    public Session getBySessionId(String sessionId) {
        return sessionRepository.findBySessionId(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("会话不存在"));
    }

    public Session getBySessionIdAndUser(String sessionId, User user) {
        Session s = getBySessionId(sessionId);
        if (!s.getUser().getId().equals(user.getId())) {
            throw new ForbiddenException("无权访问该会话");
        }
        return s;
    }

    @Transactional
    public void delete(String sessionId, User user) {
        Session s = getBySessionIdAndUser(sessionId, user);
        messageRepository.deleteBySession(s);
        sessionRepository.delete(s);
    }
}
