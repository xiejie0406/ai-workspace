package com.ruoyi.paiagent.common;

import java.io.IOException;
import java.net.InetAddress;
import java.net.Proxy;
import java.util.List;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.Request;

/** 有限的公网资源读取；DNS在实际连接时校验，不跟随重定向，不使用系统代理。 */
public final class PaiAgentHttpRead {
    private PaiAgentHttpRead() { }
    private static final OkHttpClient CLIENT = new OkHttpClient.Builder()
        .proxy(Proxy.NO_PROXY).followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false)
        .connectTimeout(10, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).callTimeout(60, TimeUnit.SECONDS)
        .dns(host -> {
            List<InetAddress> addresses = List.of(InetAddress.getAllByName(host));
            for (InetAddress address : addresses) {
                byte[] bytes = address.getAddress();
                if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
                    || address.isSiteLocalAddress() || address.isMulticastAddress()
                    || (bytes.length == 16 && (bytes[0] & 0xfe) == 0xfc))
                    throw new java.net.UnknownHostException("不允许读取内部网络地址");
            }
            return addresses;
        }).build();
    public static byte[] read(String url, int limit) throws IOException {
        Request request = new Request.Builder().url(url).get().build();
        if (!List.of("http", "https").contains(request.url().scheme()) || !request.url().username().isEmpty()
            || !request.url().password().isEmpty()) throw new IOException("资源地址必须为无凭据的HTTP(S)地址");
        try (var response = CLIENT.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) throw new IOException("资源读取失败，HTTP " + response.code());
            if (response.body().contentLength() > limit) throw new IOException("资源超过读取上限");
            try (var stream = response.body().byteStream()) {
                byte[] data = stream.readNBytes(limit + 1);
                if (data.length > limit) throw new IOException("资源超过读取上限");
                return data;
            }
        }
    }
}
