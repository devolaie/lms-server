package ovh.devolaie.lms.api.admin.statistics.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import ovh.devolaie.lms.api.admin.statistics.service.ApiStatisticsService;

import java.io.IOException;

@Component
public class ApiStatisticsFilter extends OncePerRequestFilter {
    private final ApiStatisticsService statisticsService;

    public ApiStatisticsFilter(ApiStatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    )
            throws ServletException, IOException {

        statisticsService.increment(
                request.getRequestURI(),
                request.getMethod()
        );
        filterChain.doFilter(request, response);
    }
}
