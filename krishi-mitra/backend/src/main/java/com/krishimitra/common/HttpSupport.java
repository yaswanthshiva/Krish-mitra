package com.krishimitra.common;

import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

public final class HttpSupport {
    private HttpSupport() {}

    public static RestClient client(String baseUrl, Duration readTimeout) {
        HttpClient hc = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(6)).build();
        JdkClientHttpRequestFactory f = new JdkClientHttpRequestFactory(hc);
        f.setReadTimeout(readTimeout);
        RestClient.Builder b = RestClient.builder().requestFactory(f);
        if (baseUrl != null) b.baseUrl(baseUrl);
        return b.build();
    }
}
