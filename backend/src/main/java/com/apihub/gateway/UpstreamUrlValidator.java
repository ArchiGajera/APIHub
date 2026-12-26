package com.apihub.gateway;

import java.net.*;
import java.util.*;

/**
 * SSRF guard. Returns the validated addresses; the forwarder must connect to one of
 * these rather than resolving again (DNS rebinding), and must not follow redirects.
 */
public final class UpstreamUrlValidator {
    public interface Resolver { InetAddress[] resolve(String host) throws UnknownHostException; }

    private final Resolver resolver;
    private final Set<String> localAllowlist; // exact host:port, local profile only

    public UpstreamUrlValidator(Resolver resolver, Set<String> localAllowlist) {
        this.resolver = resolver;
        this.localAllowlist = Set.copyOf(localAllowlist);
    }

    public List<InetAddress> validate(String url) {
        URI uri;
        try { uri = new URI(url); } catch (URISyntaxException e) { throw reject("URL is not valid"); }
        var scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!scheme.equals("http") && !scheme.equals("https")) throw reject("Only http and https are allowed");
        if (uri.getHost() == null || uri.getRawUserInfo() != null || uri.getRawQuery() != null || uri.getRawFragment() != null)
            throw reject("URL must have a host and no credentials, query or fragment");
        int port = uri.getPort() != -1 ? uri.getPort() : scheme.equals("http") ? 80 : 443;
        InetAddress[] found;
        try { found = resolver.resolve(uri.getHost()); } catch (UnknownHostException e) { throw reject("Host cannot be resolved"); }
        if (found.length == 0) throw reject("Host cannot be resolved");
        boolean allowed = localAllowlist.contains(uri.getHost().toLowerCase(Locale.ROOT) + ":" + port);
        if (!allowed && !Arrays.stream(found).allMatch(UpstreamUrlValidator::isPublic)) throw reject("Destination is not a public address");
        return List.of(found);
    }

    static boolean isPublic(InetAddress a) {
        if (a.isAnyLocalAddress() || a.isLoopbackAddress() || a.isLinkLocalAddress() || a.isSiteLocalAddress() || a.isMulticastAddress())
            return false;
        byte[] b = a.getAddress();
        int x = b[0] & 255, y = b[1] & 255, z = b[2] & 255;
        if (a instanceof Inet4Address)
            return !(x == 0 || x >= 240 || (x == 100 && y >= 64 && y < 128) || (x == 192 && y == 0 && (z == 0 || z == 2))
                || (x == 192 && y == 88 && z == 99) || (x == 198 && (y == 18 || y == 19)) || (x == 198 && y == 51 && z == 100)
                || (x == 203 && y == 0 && z == 113));
        // IPv6: global unicast only, without Teredo, documentation and 6to4 ranges
        return (x & 0xe0) == 0x20 && !(x == 0x20 && y == 1 && (z == 0 || (z == 0x0d && (b[3] & 255) == 0xb8)))
            && !(x == 0x20 && y == 2);
    }

    private static IllegalArgumentException reject(String why) { return new IllegalArgumentException(why); }
}
