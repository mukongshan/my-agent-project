package org.backend.javabackend.config;

import org.backend.javabackend.annotation.CurrentUserId;
import org.springframework.core.MethodParameter;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

/**
 * 从请求头 X-User-Id 解析当前用户 ID（无 JWT 时默认 "default"）
 */
public class CurrentUserIdResolver implements HandlerMethodArgumentResolver {

    private static final String HEADER_USER_ID = "X-User-Id";
    private static final String DEFAULT_USER_ID = "default";

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(CurrentUserId.class)
                && parameter.getParameterType().equals(String.class);
    }

    @Override
    public Object resolveArgument(@NonNull MethodParameter parameter,
                                  ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest,
                                  WebDataBinderFactory binderFactory) {
        Object attr = webRequest.getAttribute(AuthInterceptor.REQUEST_ATTR_USER_ID, 0);
        if (attr instanceof String s && !s.isBlank()) return s;
        String userId = webRequest.getHeader(HEADER_USER_ID);
        return userId != null && !userId.isBlank() ? userId.trim() : DEFAULT_USER_ID;
    }

    public static WebMvcConfigurer configurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
                resolvers.add(new CurrentUserIdResolver());
            }
        };
    }
}
