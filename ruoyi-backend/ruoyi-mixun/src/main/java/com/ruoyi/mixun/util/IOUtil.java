package com.ruoyi.mixun.util;

import java.io.IOException;
import java.io.InputStream;

public class IOUtil {

    private static final int BUFFER_SIZE = 4096;

    public static String read(InputStream inputStream, String charset) throws IOException {
        byte[] buffer = new byte[BUFFER_SIZE];
        int len = 0;

        StringBuilder sb = new StringBuilder();
        while ((len = inputStream.read(buffer)) != -1) {
            sb.append(new String(buffer, 0, len, charset));
        }
        return sb.toString();
    }

}
