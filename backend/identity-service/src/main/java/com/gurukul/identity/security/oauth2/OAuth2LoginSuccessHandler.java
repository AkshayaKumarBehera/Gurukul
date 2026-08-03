package com.gurukul.identity.security.oauth2;

import com.gurukul.common.security.UserPrincipal;
import com.gurukul.identity.iam.entity.Role;
import com.gurukul.identity.iam.entity.User;
import com.gurukul.identity.iam.repository.UserRepository;
import com.gurukul.identity.security.UserPrincipalFactory;
import com.gurukul.identity.security.jwt.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.util.Set;

/**
 * Once Google has authenticated the user, this issues Gurukul's own JWT
 * pair and redirects back to the frontend with them — the rest of the
 * platform only ever deals with our tokens, never Google's, matching the
 * Architecture doc's identity-service design.
 */
@Component
@RequiredArgsConstructor
public class OAuth2LoginSuccessHandler implements AuthenticationSuccessHandler {

    private final UserRepository userRepository;
    private final JwtService jwtService;

    @Value("${gurukul.oauth2.redirect-uri:http://localhost:3000/oauth2/callback}")
    private String redirectUri;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication)
            throws IOException {
        OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();
        String email = oAuth2User.getAttribute("email");
        String name = oAuth2User.getAttribute("name");

        User user = userRepository.findByEmailAndDeletedAtIsNull(email)
                .orElseGet(() -> userRepository.save(User.builder()
                        .email(email)
                        .fullName(name != null ? name : email)
                        .oauthProvider("google")
                        .roles(Set.of(Role.CANDIDATE))
                        .build()));

        UserPrincipal principal = UserPrincipalFactory.from(user);
        String accessToken = jwtService.generateAccessToken(principal);
        String refreshToken = jwtService.issueRefreshToken(user.getId());

        String target = UriComponentsBuilder.fromUriString(redirectUri)
                .queryParam("accessToken", accessToken)
                .queryParam("refreshToken", refreshToken)
                .build()
                .toUriString();
        response.sendRedirect(target);
    }
}
