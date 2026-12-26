package com.apihub.gateway;

import static org.junit.jupiter.api.Assertions.*;
import java.net.InetAddress;
import java.util.Set;
import org.junit.jupiter.api.Test;

class UpstreamUrlValidatorTest {
    // InetAddress.getAllByName parses literal IPs without DNS
    private final UpstreamUrlValidator strict = new UpstreamUrlValidator(InetAddress::getAllByName, Set.of());

    private void rejected(String url) { assertThrows(IllegalArgumentException.class, () -> strict.validate(url), url); }

    @Test void blocksInternalDestinations() {
        for (var host : new String[] {"127.0.0.1", "0.0.0.0", "10.0.0.5", "172.16.0.1", "192.168.1.1", "169.254.169.254",
                "100.64.0.1", "224.0.0.1", "255.255.255.255", "[::1]", "[fd00::1]", "[fe80::1]", "[::ffff:127.0.0.1]",
                "[2002:7f00:1::]", "[2001:db8::1]"})
            rejected("http://" + host + "/");
    }
    @Test void blocksOtherSchemesAndCredentials() {
        rejected("file:///etc/passwd");
        rejected("ftp://93.184.216.34/");
        rejected("http://user:pass@93.184.216.34/");
    }
    @Test void allowsPublicAddresses() {
        assertEquals(1, strict.validate("https://93.184.216.34/api").size());
        assertEquals(1, strict.validate("https://[2606:4700:4700::1111]/").size());
    }
    @Test void rejectsHostWithAnyPrivateRecord() {
        var mixed = new UpstreamUrlValidator(h -> new InetAddress[] {
            InetAddress.getByName("93.184.216.34"), InetAddress.getByName("10.0.0.1")}, Set.of());
        assertThrows(IllegalArgumentException.class, () -> mixed.validate("https://example.com"));
    }
    @Test void localAllowlistIsExact() {
        var local = new UpstreamUrlValidator(h -> new InetAddress[] {InetAddress.getByName("172.18.0.2")}, Set.of("demo-api:9000"));
        assertEquals(1, local.validate("http://demo-api:9000").size());
        assertThrows(IllegalArgumentException.class, () -> local.validate("http://demo-api:5432"));
    }
}
