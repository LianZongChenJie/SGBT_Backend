package org.jeecg.modules.bems.mqtt.handler;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.bems.mqtt.vo.HandleResult;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 设备消息路由器（按 cmd 分发）。
 * <p>
 * 现场主题格式：/{productKey}/{deviceName}/user/update
 * 第 1 段永远是产品标识，不能当设备类型用，因此改为按报文里的 cmd 分发。
 * <p>
 * 忽略规则：
 * 1. 心跳 mqtt_herat（厂商拼写错误，原样匹配）
 * 2. 离线通知 offline
 * 3. 所有以 _rsp 结尾的应答消息
 */
@Slf4j
@Component
public class DeviceMessageRouter {

    /** 不处理的命令 */
    private static final Set<String> IGNORED_CMDS = new HashSet<>(Arrays.asList(
            "mqtt_herat", "mqtt_heart", "offline", "online", "heartbeat"
    ));

    private final Map<String, CmdHandler> handlerMap;

    public DeviceMessageRouter(List<CmdHandler> handlers) {
        Map<String, CmdHandler> map = new HashMap<>();
        if (handlers != null) {
            for (CmdHandler handler : handlers) {
                Set<String> cmds = handler.supportCmds();
                if (cmds == null) {
                    continue;
                }
                for (String cmd : cmds) {
                    map.put(cmd, handler);
                }
            }
        }
        this.handlerMap = map;
        log.info("MQTT 命令处理器注册完成: {}", map.keySet());
    }

    /**
     * 路由并处理一条消息
     *
     * @return 需要应答时返回 HandleResult，否则返回 null
     */
    public HandleResult route(String topic, String payload) {
        JSONObject json;
        try {
            json = JSON.parseObject(payload);
        } catch (Exception e) {
            log.warn("报文解析失败 topic={}, payload={}", topic, payload);
            return null;
        }
        if (json == null) {
            return null;
        }

        String cmd = json.getString("cmd");
        if (cmd == null || cmd.trim().isEmpty()) {
            return null;
        }
        cmd = cmd.trim();

        if (IGNORED_CMDS.contains(cmd) || cmd.endsWith("_rsp")) {
            log.debug("忽略消息 cmd={}, topic={}", cmd, topic);
            return null;
        }

        String[] route = parseTopic(topic);
        String productKey = route[0];
        String deviceName = firstNonBlank(json.getString("device_name"), route[1]);

        CmdHandler handler = handlerMap.get(cmd);
        if (handler == null) {
            log.info("未注册的 cmd={}, topic={}, deviceName={}", cmd, topic, deviceName);
            return null;
        }

        try {
            return handler.handle(topic, payload, productKey, deviceName, json);
        } catch (Exception e) {
            log.error("处理消息失败 cmd={}, topic={}, deviceName={}", cmd, topic, deviceName, e);
            return null;
        }
    }

    /**
     * 解析主题：/{productKey}/{deviceName}/user/update
     */
    private String[] parseTopic(String topic) {
        String[] result = new String[]{"", ""};
        if (topic == null) {
            return result;
        }
        List<String> segments = new ArrayList<>();
        for (String s : topic.split("/")) {
            if (s != null && !s.trim().isEmpty()) {
                segments.add(s.trim());
            }
        }
        if (segments.size() >= 1) {
            result[0] = segments.get(0);
        }
        if (segments.size() >= 2) {
            result[1] = segments.get(1);
        }
        return result;
    }

    private String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String v : values) {
            if (v != null && !v.trim().isEmpty()) {
                return v.trim();
            }
        }
        return null;
    }
}
