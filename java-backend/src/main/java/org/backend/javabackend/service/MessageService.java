package org.backend.javabackend.service;

import org.backend.javabackend.entity.Message;
import org.backend.javabackend.entity.Session;
import org.backend.javabackend.repository.MessageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class MessageService {

    private final MessageRepository messageRepository;

    public MessageService(MessageRepository messageRepository) {
        this.messageRepository = messageRepository;
    }

    public List<Message> listBySession(Session session) {
        return messageRepository.findBySessionOrderByTimestampAsc(session);
    }

    /**
     * 最近 N 条消息，转为 my-agent 的 history 格式
     */
    public List<AgentChatHistoryItem> getRecentHistory(Session session, int maxCount) {
        List<Message> all = messageRepository.findBySessionOrderByTimestampAsc(session);
        int from = Math.max(0, all.size() - maxCount);
        return all.subList(from, all.size()).stream()
                .map(m -> new AgentChatHistoryItem(m.getRole().name(), m.getContent()))
                .collect(Collectors.toList());
    }

    @Transactional
    public Message saveUserMessage(Session session, String content) {
        Message m = Message.builder()
                .session(session)
                .role(Message.MessageRole.user)
                .content(content)
                .timestamp(LocalDateTime.now())
                .build();
        return messageRepository.save(m);
    }

    @Transactional
    public Message saveAssistantMessage(Session session, String content) {
        Message m = Message.builder()
                .session(session)
                .role(Message.MessageRole.assistant)
                .content(content)
                .timestamp(LocalDateTime.now())
                .build();
        return messageRepository.save(m);
    }

    @Transactional
    public void deleteBySession(Session session) {
        messageRepository.deleteBySession(session);
    }

    public record AgentChatHistoryItem(String role, String content) {}
}
