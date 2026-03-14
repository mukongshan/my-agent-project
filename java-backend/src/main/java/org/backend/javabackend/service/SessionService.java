package org.backend.javabackend.service;

import org.backend.javabackend.dto.CreateSessionRequest;
import org.backend.javabackend.dto.MessageResponse;
import org.backend.javabackend.dto.SessionDetailResponse;
import org.backend.javabackend.dto.SessionSummaryResponse;
import org.backend.javabackend.entity.Message;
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
import java.util.stream.Collectors;

@Service
public class SessionService {

    private final SessionRepository sessionRepository;
    private final MessageRepository messageRepository;
    private final UserService userService;

    public SessionService(SessionRepository sessionRepository,
                          MessageRepository messageRepository,
                          UserService userService) {
        this.sessionRepository = sessionRepository;
        this.messageRepository = messageRepository;
        this.userService = userService;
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

    @Transactional(readOnly = true)
    public List<SessionSummaryResponse> listSessionSummaries(String userId) {
        User user = userService.getByUserId(userId);
        List<Session> list = listByUser(user);
        return list.stream()
                .map(s -> SessionSummaryResponse.builder()
                        .id(s.getSessionId())
                        .title(s.getTitle())
                        .messageCount(0)
                        .updatedAt(s.getUpdatedAt())
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional
    public SessionSummaryResponse createSession(String userId, CreateSessionRequest req) {
        User user = userService.getByUserId(userId);
        String title = req != null && req.getTitle() != null ? req.getTitle() : "新对话";
        Session s = create(user, title);
        return SessionSummaryResponse.builder()
                .id(s.getSessionId())
                .title(s.getTitle())
                .messageCount(0)
                .updatedAt(s.getUpdatedAt())
                .build();
    }

    @Transactional(readOnly = true)
    public SessionDetailResponse getSessionDetail(String userId, String sessionId) {
        User user = userService.getByUserId(userId);
        Session s = getBySessionIdAndUser(sessionId, user);
        List<Message> messages = messageRepository.findBySessionOrderByTimestampAsc(s);
        List<MessageResponse> msgRes = messages.stream()
                .map(m -> MessageResponse.builder()
                        .role(m.getRole().name())
                        .content(m.getContent())
                        .timestamp(m.getTimestamp())
                        .build())
                .collect(Collectors.toList());
        return SessionDetailResponse.builder()
                .id(s.getSessionId())
                .messages(msgRes)
                .build();
    }

    @Transactional
    public void deleteSession(String userId, String sessionId) {
        User user = userService.getByUserId(userId);
        delete(sessionId, user);
    }
}
