package org.backend.javabackend.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * my-agent SSE 事件：data: {"content": "片段"} 或 {"done": true} 或 {"error": "..."}
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class AgentStreamEvent {
    private String content;
    private Boolean done;
    private String error;

    public boolean isContent() {
        return content != null;
    }
    public boolean isDone() {
        return Boolean.TRUE.equals(done);
    }
    public boolean isError() {
        return error != null && !error.isBlank();
    }
}
