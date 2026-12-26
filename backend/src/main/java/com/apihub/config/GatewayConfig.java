package com.apihub.config;

import com.apihub.gateway.UpstreamUrlValidator;
import java.net.InetAddress;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;

@Configuration
public class GatewayConfig {
    @Bean UpstreamUrlValidator upstreamUrlValidator(@Value("${app.upstream-allowlist:}") Set<String> allowlist) {
        return new UpstreamUrlValidator(InetAddress::getAllByName, allowlist);
    }
}
