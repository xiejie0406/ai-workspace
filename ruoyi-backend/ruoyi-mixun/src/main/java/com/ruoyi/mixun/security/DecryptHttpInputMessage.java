package com.ruoyi.mixun.security;

import com.ruoyi.mixun.util.IOUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpInputMessage;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;

@Slf4j
public class DecryptHttpInputMessage implements HttpInputMessage {

    private static final String DEFAULT_CHARSET = "UTF-8";

    private HttpInputMessage inputMessage;
    private String charset;
    private Crypto crypto;

    public DecryptHttpInputMessage(HttpInputMessage inputMessage, Crypto crypto) {
        this.inputMessage = inputMessage;
        this.charset = DEFAULT_CHARSET;
        this.crypto = crypto;
    }

    public DecryptHttpInputMessage(HttpInputMessage inputMessage, String charset, Crypto crypto) {
        this.inputMessage = inputMessage;
        this.charset = charset;
        this.crypto = crypto;
    }

    @Override
    public InputStream getBody() throws IOException {
        String content = IOUtil.read(inputMessage.getBody(), charset);
        if (log.isInfoEnabled()) {
            log.info("[Data before decrypt] ==> {}", content);
        }

        String decryptBody = crypto.decrypt(content, Charset.forName(charset));
        if (log.isInfoEnabled()) {
            log.info("[Data after decrypt] ==> {}", decryptBody);
        }

        return new ByteArrayInputStream(decryptBody.getBytes(charset));
    }

    @Override
    public HttpHeaders getHeaders() {
        return inputMessage.getHeaders();
    }

}
