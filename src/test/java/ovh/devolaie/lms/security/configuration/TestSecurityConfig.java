package ovh.devolaie.lms.security.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import ovh.devolaie.lms.api.admin.statistics.filter.ApiStatisticsFilter;

@Configuration
@Profile({"test & !repoTest"})
public class TestSecurityConfig {
    private final ApiStatisticsFilter statisticsFilter;

    public TestSecurityConfig(ApiStatisticsFilter statisticsFilter) {
        this.statisticsFilter = statisticsFilter;
    }

    @Bean
    public SecurityFilterChain testFilterChain(HttpSecurity http) throws Exception {
        http
                .securityMatcher("/**").authorizeHttpRequests(rmr -> rmr
                        .anyRequest().permitAll()
                )
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterAfter(statisticsFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
