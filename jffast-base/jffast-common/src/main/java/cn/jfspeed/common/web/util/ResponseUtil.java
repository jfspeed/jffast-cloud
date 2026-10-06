package cn.jfspeed.common.web.util;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

import cn.hutool.core.io.IoUtil;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;

/**
 * @author jffast
 */
@Slf4j
public class ResponseUtil {

    public static void writeString(HttpServletResponse response, String content) {
        response.setContentType("text/plain;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-cache");

        OutputStream out = null;
        try {
            out = response.getOutputStream();
            IoUtil.write(out, StandardCharsets.UTF_8, false, content);
            out.flush();
        } catch (Exception e) {
            throw new RuntimeException("响应字符串写入失败", e);
        } finally {
            IoUtil.close(out);
        }
    }

    public static void writeJson(HttpServletResponse response, String jsonContent) {
        response.setContentType("application/json;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-cache");

        OutputStream out = null;
        try {
            out = response.getOutputStream();
            IoUtil.write(out, StandardCharsets.UTF_8, false, jsonContent);
            out.flush();
        } catch (Exception e) {
            throw new RuntimeException("JSON字符串返回失败", e);
        } finally {
            IoUtil.close(out);
        }
    }
}
