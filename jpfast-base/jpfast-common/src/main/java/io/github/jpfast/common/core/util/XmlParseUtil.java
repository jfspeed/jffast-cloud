package io.github.jpfast.common.core.util;

import java.io.StringReader;

import org.dom4j.Document;
import org.dom4j.Element;
import org.dom4j.io.SAXReader;
import org.springframework.util.StringUtils;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class XmlParseUtil {

    public static String getParamFromXml(String xmlStr, String paramName) {
        if (!StringUtils.hasText(xmlStr)) {
            log.warn("XML字符串为空，无法解析");
            return null;
        }

        SAXReader saxReader = new SAXReader();
        try {
            saxReader.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            saxReader.setFeature("http://xml.org/sax/features/external-general-entities", false);
            saxReader.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            Document document = saxReader.read(new StringReader(xmlStr));

            Element rootElement = document.getRootElement();
            if (rootElement == null || !"msg".equals(rootElement.getName())) {
                log.warn("XML根节点不是msg，解析失败");
                return null;
            }

            String fromUsername = rootElement.attributeValue(paramName);
            if (!StringUtils.hasText(fromUsername)) {
                log.warn("msg节点未找到{}属性", paramName);
                return null;
            }

            return fromUsername;

        } catch (Exception e) {
            log.error("XML解析失败（格式错误或编码问题）：{}", e.getMessage(), e);
        }

        return null;
    }

    public static void main(String[] args) {
        String xmlStr = "<msg fromusername=\"xxxx\"  cardversion=\"\" extflag=\"0\"></msg>";

        String fromUsername = getParamFromXml(xmlStr, "fromusername");
        log.info("解析到的fromusername：{}", fromUsername);
        String encryptusername = getParamFromXml(xmlStr, "encryptusername");
        log.info("解析到的encryptusername：{}", encryptusername);
    }
}
