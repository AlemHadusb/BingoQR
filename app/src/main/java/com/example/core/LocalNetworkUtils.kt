package com.example.core

import java.net.Inet4Address
import java.net.NetworkInterface

data class LocalNetworkStatus(
  val primaryIp: String,
  val allLocalIps: List<String>,
  val isHotspotLikely: Boolean,
)

object LocalNetworkUtils {
  fun detectLocalIpAddresses(): LocalNetworkStatus {
    val candidates = mutableListOf<Pair<Int, String>>()
    try {
      val interfaces = NetworkInterface.getNetworkInterfaces() ?: return fallbackStatus()
      while (interfaces.hasMoreElements()) {
        val iface = interfaces.nextElement()
        if (!iface.isUp || iface.isLoopback) continue
        val name = iface.name.lowercase()
        val addresses = iface.inetAddresses
        while (addresses.hasMoreElements()) {
          val addr = addresses.nextElement()
          if (addr is Inet4Address && !addr.isLoopbackAddress) {
            val ip = addr.hostAddress ?: continue
            val priority =
              when {
                ip == "192.168.43.1" -> 100
                name.startsWith("ap") || name.contains("swlan") -> 95
                ip.startsWith("192.168.43.") -> 90
                name.startsWith("wlan") -> 80
                ip.startsWith("192.168.") -> 70
                ip.startsWith("172.") -> 60
                ip.startsWith("10.") -> 50
                else -> 10
              }
            candidates.add(priority to ip)
          }
        }
      }
    } catch (_: Exception) {
      return fallbackStatus()
    }

    if (candidates.isEmpty()) {
      return fallbackStatus()
    }

    val sorted = candidates.sortedByDescending { it.first }.map { it.second }.distinct()
    val primary = sorted.first()
    val hotspotLikely =
      primary.startsWith("192.168.43.") ||
        primary.startsWith("192.168.") ||
        primary.startsWith("172.") ||
        primary.startsWith("10.")
    return LocalNetworkStatus(
      primaryIp = primary,
      allLocalIps = sorted,
      isHotspotLikely = hotspotLikely,
    )
  }

  private fun fallbackStatus(): LocalNetworkStatus {
    return LocalNetworkStatus(
      primaryIp = "192.168.43.1",
      allLocalIps = emptyList(),
      isHotspotLikely = false,
    )
  }
}
