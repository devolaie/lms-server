package ovh.devolaie.lms.security.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import ovh.devolaie.lms.api.admin.statistics.filter.ApiStatisticsFilter;
import ovh.devolaie.lms.security.filter.FirebaseAuthFilter;

@Configuration
@EnableWebSecurity
@Profile({"!test & !repoTest"})
public class SecurityConfig {
    private final FirebaseAuthFilter firebaseAuthFilter;
    private final ApiStatisticsFilter statisticsFilter;

    public SecurityConfig(FirebaseAuthFilter firebaseAuthFilter, ApiStatisticsFilter statisticsFilter) {
        this.firebaseAuthFilter = firebaseAuthFilter;
        this.statisticsFilter = statisticsFilter;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .securityMatcher("/**").authorizeHttpRequests(rmr -> rmr
                        .requestMatchers("/api/v1/tools")
                        .permitAll()
                        .requestMatchers("/api/v1/admin/**")
                        .hasRole("ADMIN")
                        .requestMatchers("/api/v1/instructor/**")
                        .hasRole("INSTRUCTOR")
                        .requestMatchers("/api/v1/**").authenticated()
                )
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(
                        session ->
                                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .addFilterBefore(
                        firebaseAuthFilter,
                        UsernamePasswordAuthenticationFilter.class
                )
                .addFilterAfter(
                        statisticsFilter,
                        FirebaseAuthFilter.class
                );

        return http.build();
    }
}
