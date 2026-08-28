package com.example.wechatlogin.wechat;

import com.example.wechatlogin.common.BusinessException;
import java.io.StringReader;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

/**
 * 安全解析微信回调 XML，提取事件、openid 和二维码场景值。
 */
@Component
public class WechatXmlParser {

    /**
     * 把微信 XML 转换为业务事件。
     *
     * @param xml 微信 XML
     * @return 微信事件
     */
    public WechatEvent parse(String xml) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setExpandEntityReferences(false);
            Document document = factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
            String msgType = text(document, "MsgType");
            String event = text(document, "Event");
            String openid = text(document, "FromUserName");
            String eventKey = text(document, "EventKey");
            return new WechatEvent(msgType, event, openid, eventKey, parseSceneId(event, eventKey));
        } catch (Exception exception) {
            throw new BusinessException("微信消息解析失败");
        }
    }

    private String parseSceneId(String event, String eventKey) {
        if (eventKey == null || eventKey.isBlank()) {
            return "";
        }
        if ("subscribe".equalsIgnoreCase(event) && eventKey.startsWith("qrscene_")) {
            return eventKey.substring("qrscene_".length());
        }
        return eventKey;
    }

    private String text(Document document, String tagName) {
        NodeList nodes = document.getElementsByTagName(tagName);
        if (nodes.getLength() == 0 || nodes.item(0) == null) {
            return "";
        }
        return nodes.item(0).getTextContent();
    }
}
