package cn.knowflow.vendor.http;

import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpHeaders;
import org.springframework.util.MultiValueMap;

/** Spring6的HttpHeaders.addAll(MultiValueMap)在Spring7中移除；保持原追加语义。 */
public final class HttpHeadersCompat {
    private HttpHeadersCompat() { }

    public static void addAll(HttpHeaders target, Object source) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(source, "source");
        // Spring7的HttpHeaders不再实现MultiValueMap；旧调用栈可能传入这两种对象。
        if (source instanceof HttpHeaders headers) {
            headers.forEach(target::addAll);
        } else if (source instanceof MultiValueMap<?, ?> values) {
            values.forEach((name, entries) -> {
                @SuppressWarnings("unchecked") List<String> strings = (List<String>) entries;
                target.addAll((String) name, strings);
            });
        } else {
            throw new IllegalArgumentException("Unsupported HTTP header source");
        }
    }
}
