package pe.edu.utp.ajuste.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

@Configuration
public class HttpConfig {

    @Bean
    public RestTemplate restTemplate(@Value("${http.connect-timeout}") int connectTimeout,
                                     @Value("${http.read-timeout}") int readTimeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeout);
        factory.setReadTimeout(readTimeout);

        RestTemplate rt = new RestTemplate(factory);
        rt.getInterceptors().add((request, body, execution) -> {
            request.getHeaders().set("Accept", "application/json");
            request.getHeaders().set("User-Agent", "Mozilla/5.0 (ComparaPrecios-UTP/0.1 ajuste-service)");
            return execution.execute(request, body);
        });
        return rt;
    }
}
