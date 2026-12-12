package com.ruoyi.knowflow;

import static org.junit.jupiter.api.Assertions.*;
import cn.knowflow.vendor.http.HttpHeadersCompat;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.util.LinkedMultiValueMap;

class KnowFlowHttpCompatibilityMigrationTest {
    @Test void spring6MultiValueMapPreservesAppendOrder() {
        var target = new HttpHeaders();
        target.add("X-Test", "first");
        var values = new LinkedMultiValueMap<String, String>();
        values.put("X-Test", List.of("second", "third"));
        HttpHeadersCompat.addAll(target, values);
        assertEquals(List.of("first", "second", "third"), target.get("X-Test"));
    }

    @Test void spring7HeadersSourceDoesNotRequireMultiValueMapInterface() {
        var target = new HttpHeaders();
        var source = new HttpHeaders();
        source.add("X-Test", "value");
        HttpHeadersCompat.addAll(target, source);
        assertEquals("value", target.getFirst("X-Test"));
        assertFalse(Object.class.cast(source) instanceof org.springframework.util.MultiValueMap);
    }

    @Test void invalidSourcesAreRejected() {
        assertThrows(NullPointerException.class, () -> HttpHeadersCompat.addAll(new HttpHeaders(), null));
        assertThrows(IllegalArgumentException.class, () -> HttpHeadersCompat.addAll(new HttpHeaders(), "invalid"));
    }
}
