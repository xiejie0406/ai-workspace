package com.ruoyi.mixun.util;

import lombok.extern.slf4j.Slf4j;
import okhttp3.*;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Slf4j
public class HttpUtils {

    public static final MediaType JSON = MediaType.parse("application/json; charset=UTF-8");
    public static final MediaType HTML = MediaType.parse("text/html; charset=UTF-8");
    public static final MediaType PLAIN = MediaType.parse("text/plain");
    public static final MediaType FORM = MediaType.parse("application/x-www-form-urlencoded");

    private static OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(5L, TimeUnit.SECONDS)
            .readTimeout(5L, TimeUnit.SECONDS)
            .build();

    /**
     * 普通http get请求
     *
     * @param url
     * @param params
     * @return
     * @throws IOException
     */
    public static String httpGet(String url, Map<String, String> params) throws IOException {
        /*
         * 拼接url参数
         */
        if (params != null && !params.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            Set<Map.Entry<String, String>> entries = params.entrySet();
            for (Map.Entry<String, String> entry : entries) {
                sb.append("&").append(entry.getKey()).append("=").append(entry.getValue());
            }
            if (sb.length() > 0) {
                url = url + "?" + sb.substring(1);
            }
        }

        /*
         * 发起http请求
         */
        Request request = new Request.Builder()
                .url(url)
                .build();

        try (Response response = client.newCall(request).execute()) {
            String responseStr = response.body().string();
            if (log.isInfoEnabled()) {
                log.info("[HTTP GET] >> url={}\n<< response={}", url, responseStr);
            }
            return responseStr;
        }
    }

    public static String httpGet(String url) throws IOException {
        return httpGet(url, null);
    }

    /**
     * post 数据
     *
     * @param url
     * @param data
     * @return
     * @throws IOException
     */
    public static String httpPost(String url, MediaType mediaType, String data) throws IOException {
        /*
         * 发起http请求
         */
        RequestBody requestBody = RequestBody.create(mediaType, data);
        Request request = new Request.Builder()
                .url(url)
                .post(requestBody)
                .build();
        try (Response response = client.newCall(request).execute()) {
            String responseStr = response.body().string();
            if (log.isInfoEnabled()) {
                log.info("[HTTP POST] >> url={}, body={}\n<< response={}", url, data, responseStr);
            }
            return responseStr;
        }
    }

    /**
     * post form表单
     *
     * @param url
     * @param params
     * @return
     * @throws IOException
     */
    public static String httpPostForm(String url, Map<String, String> params) throws IOException {
        // 构建表单
        FormBody.Builder builder = new FormBody.Builder();
        Set<Map.Entry<String, String>> entries = params.entrySet();
        for (Map.Entry<String, String> entry : entries) {
            builder.add(entry.getKey(), entry.getValue());
        }
        FormBody body = builder.build();

        Request request = new Request.Builder()
                .url(url)
                .post(body)
                .build();
        try (Response response = client.newCall(request).execute()) {
            String responseStr = response.body().string();
            if (log.isInfoEnabled()) {
                log.info("[HTTP POST] >> url={}, body={}\n<< response={}", url, body, responseStr);
            }
            return responseStr;
        }
    }

    public static String httpPostWithBasicAuth(final String url, final String user, final String password,
                                               final MediaType mediaType, final String data) throws IOException {
        OkHttpClient _client = client.newBuilder()
                .addInterceptor(new BasicAuthInterceptor(user, password))
                .connectTimeout(10L, TimeUnit.SECONDS)
                .readTimeout(30L, TimeUnit.SECONDS)
                .build();

        RequestBody requestBody = RequestBody.create(mediaType, data);
        Request request = new Request.Builder()
                .url(url)
                .post(requestBody)
                .build();
        try (Response response = _client.newCall(request).execute()) {
            String responseStr = response.body().string();
            if (log.isInfoEnabled()) {
                log.info("[HTTP POST] >> url={}, body={}\n<< response={}", url, data, responseStr);
            }
            return responseStr;
        }
    }

    static class BasicAuthInterceptor implements Interceptor {
        private String credentials;

        public BasicAuthInterceptor(String user, String password) {
            this.credentials = Credentials.basic(user, password);
        }

        @Override
        public Response intercept(Chain chain) throws IOException {
            Request request = chain.request();
            Request authenticatedRequest = request.newBuilder()
                    .header("Authorization", credentials).build();
            return chain.proceed(authenticatedRequest);
        }
    }

}
