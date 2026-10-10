package cn.jfspeed.web.filter;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.*;

/**
 * XssHttpServletRequestWrapper 测试：参数/头部 XSS 清洗。
 *
 * @author jffast
 */
@DisplayName("XssHttpServletRequestWrapper XSS 请求包装测试")
class XssHttpServletRequestWrapperTest {

    private XssHttpServletRequestWrapper wrapper() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setParameter("name", "<script>alert('xss')</script>");
        request.setParameter("plain", "normal-value");
        request.setParameter("multi", "<b>bold</b>", "safe");
        request.addHeader("h", "<i>hdr</i>");
        return new XssHttpServletRequestWrapper(request);
    }

    @Test
    @DisplayName("getParameter 应清洗 XSS 代码")
    void shouldCleanParameter() {
        XssHttpServletRequestWrapper w = wrapper();
        assertEquals("&lt;script&gt;alert('xss')&lt;/script&gt;", w.getParameter("name"));
        assertEquals("normal-value", w.getParameter("plain"));
    }

    @Test
    @DisplayName("getParameterValues 应逐个清洗")
    void shouldCleanParameterValues() {
        XssHttpServletRequestWrapper w = wrapper();
        String[] values = w.getParameterValues("multi");
        assertNotNull(values);
        assertEquals(2, values.length);
        assertEquals("&lt;b&gt;bold&lt;/b&gt;", values[0]);
        assertEquals("safe", values[1]);
    }

    @Test
    @DisplayName("getParameterValues 未命中参数应返回 null")
    void shouldReturnNullForMissingValues() {
        assertNull(wrapper().getParameterValues("missing"));
    }

    @Test
    @DisplayName("getParameterMap 应清洗全部参数值")
    void shouldCleanParameterMap() {
        var map = wrapper().getParameterMap();
        assertEquals("normal-value", map.get("plain")[0]);
        assertEquals("&lt;script&gt;alert('xss')&lt;/script&gt;", map.get("name")[0]);
        assertEquals("&lt;b&gt;bold&lt;/b&gt;", map.get("multi")[0]);
    }

    @Test
    @DisplayName("getHeader 应清洗 XSS 代码")
    void shouldCleanHeader() {
        XssHttpServletRequestWrapper w = wrapper();
        assertEquals("&lt;i&gt;hdr&lt;/i&gt;", w.getHeader("h"));
    }
}
