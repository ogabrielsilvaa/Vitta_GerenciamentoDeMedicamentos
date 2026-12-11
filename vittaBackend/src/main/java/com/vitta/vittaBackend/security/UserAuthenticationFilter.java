package com.vitta.vittaBackend.security;

import com.vitta.vittaBackend.entity.User;
import com.vitta.vittaBackend.repository.UserRepository;
import com.vitta.vittaBackend.service.security.JwtTokenService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

/**
 * Autentica cada requisição pelo JWT do header {@code Authorization: Bearer}. A conta é buscada no banco
 * a cada requisição: com token inválido, conta inexistente ou {@code INACTIVE}, a requisição segue sem
 * autenticação e o Spring Security responde 401 nas rotas protegidas.
 */
@Component
public class UserAuthenticationFilter extends OncePerRequestFilter {

    @Autowired
    private JwtTokenService jwtTokenService;

    @Autowired
    private UserRepository userRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String authorizationHeader = request.getHeader("Authorization");

        if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
            String token = authorizationHeader.replace("Bearer ", "");
            try {
                Integer userId = jwtTokenService.getUserIdFromToken(token);
                Optional<User> maybeUser = userRepository.findById(userId);

                if (maybeUser.isPresent()) {
                    User user = maybeUser.get();
                    UserDetailsImpl userDetails = new UserDetailsImpl(user);

                    if (!userDetails.isEnabled()) {
                        filterChain.doFilter(request, response);
                        return;
                    }

                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
                    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            } catch (Exception ex) {
                logger.error("Erro ao validar token: " + ex.getMessage());
            }
        }

        filterChain.doFilter(request, response);
    }

}
