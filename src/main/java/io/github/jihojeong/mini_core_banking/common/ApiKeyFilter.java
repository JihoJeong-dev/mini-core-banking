package io.github.jihojeong.mini_core_banking.common;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

//X-API-Key 헤더가 맞는 요청만 통과
@Component
public class ApiKeyFilter extends OncePerRequestFilter {

    @Value("${api-key}")
    private String apiKey;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        //요청에서 키 꺼내기
        String requestKey = request.getHeader("X-API-Key");

        //키가 없거나 틀리면 401
        if (!apiKey.equals(requestKey)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":\"UNAUTHORIZED\",\"message\":\"API 키를 확인해 주세요.\"}");
            return;
        }

        //맞으면 통과
        filterChain.doFilter(request, response);
    }

    //Swagger 화면은 키 없이 열림
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        return path.startsWith("/swagger-ui") || path.startsWith("/v3/api-docs");
    }
}
