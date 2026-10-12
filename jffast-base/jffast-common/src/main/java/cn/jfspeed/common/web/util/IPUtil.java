/*
 * Copyright 2024-2026 jffast
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package cn.jfspeed.common.web.util;

/**
 * @author jffast
 * @date 2024/1/15 10:15
 * @desc
 */

import jakarta.servlet.http.HttpServletRequest;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Enumeration;
import java.util.zip.CRC32;
import lombok.extern.slf4j.Slf4j;

@Slf4j

public class IPUtil {
    private IPUtil() {
    }

    public static String getIpAddress(HttpServletRequest request) {
        String ip = null;
        String ipAddresses = request.getHeader("X-Forwarded-For");
        String unknown = "unknown";
        if (ipAddresses == null || ipAddresses.length() == 0 || unknown.equalsIgnoreCase(ipAddresses)) {
            ipAddresses = request.getHeader("Proxy-Client-IP");
        }

        if (ipAddresses == null || ipAddresses.length() == 0 || unknown.equalsIgnoreCase(ipAddresses)) {
            ipAddresses = request.getHeader("WL-Proxy-Client-IP");
        }

        if (ipAddresses == null || ipAddresses.length() == 0 || unknown.equalsIgnoreCase(ipAddresses)) {
            ipAddresses = request.getHeader("HTTP_CLIENT_IP");
        }

        if (ipAddresses == null || ipAddresses.length() == 0 || unknown.equalsIgnoreCase(ipAddresses)) {
            ipAddresses = request.getHeader("X-Real-IP");
        }

        if (ipAddresses != null && ipAddresses.length() != 0) {
            ip = ipAddresses.split(",")[0];
        }

        if (ip == null || ip.length() == 0 || unknown.equalsIgnoreCase(ipAddresses)) {
            ip = request.getRemoteAddr();
        }

        return ip;
    }

    /**
     * 获取本机有效IPv4地址（非回环地址、非虚拟机地址*
     * @return 有效IPv4地址，若未找到则返回null
     */
    public static String getLocalIp() {
        try {
            // 遍历所有网络接*
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface ni = interfaces.nextElement();
                // 过滤*27.0.0.1和已关闭的接*
                if (ni.isLoopback() || !ni.isUp()) {
                    continue;
                }

                // 遍历接口下的所有IP地址
                Enumeration<InetAddress> addresses = ni.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    // 只保留IPv4地址，且不是回环地址
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        String ip = addr.getHostAddress();
                        // 可根据需求添加更多过滤条件（如排除虚拟机IP*
                        if (!isVirtualMachineIp(ip)) {
                            return ip;
                        }
                    }
                }
            }
        } catch (SocketException e) {
            log.error("Operation failed", e);
        }
        return null;
    }

    /**
     * 判断是否为常见虚拟机IP（可根据实际环境调整*
     * 虚拟机IP通常在特定网段（如VMware*92.168.150.x，VirtualBox*92.168.56.x等）
     */
    private static boolean isVirtualMachineIp(String ip) {
        // 示例：排除VMware和VirtualBox常见网段
        return ip.startsWith("192.168.150.")
                || ip.startsWith("192.168.56.")
                || ip.startsWith("10.0.2."); // VirtualBox NAT模式常见网段
    }

    /**
     * 根据IP地址计算workerId
     * @param ip IP地址
     * @param workerIdBits workerId位数 机器 ID 的最大*= (1 << workerIdBits) - 1
     *                    3: 0-7
     *                    4: 0-15
     *                    5: 0-31
     *                    6: 0-63
     *                    7: 0-127
     *                    8: 0-255
     *                    9: 0-511
     * @return workerId
     */
    public static int getWorkerIdByIp(String ip, int workerIdBits) {
        // 1. 计算IP的CRC32哈希*
        CRC32 crc32 = new CRC32();
        crc32.update(ip.getBytes());
        long hash = crc32.getValue();
        // 2. 取模映射*workerIdBits 范围* ~ 2^workerIdBits - 1*
        int maxWorkerId = (1 << workerIdBits) - 1;
        return (int) (hash & maxWorkerId); // 等价*hash % (maxWorkerId + 1)
    }
}
